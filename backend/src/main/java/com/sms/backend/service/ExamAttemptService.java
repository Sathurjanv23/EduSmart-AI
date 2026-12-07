package com.sms.backend.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.sms.backend.exception.ApiException;
import com.sms.backend.model.Exam;
import com.sms.backend.model.ExamAttempt;
import com.sms.backend.model.Question;
import com.sms.backend.model.Student;
import com.sms.backend.repository.ExamAttemptRepository;
import com.sms.backend.security.TenantContext;

@Service
public class ExamAttemptService {

    private final ExamAttemptRepository attemptRepository;
    private final ExamService examService;
    private final QuestionService questionService;

    public ExamAttemptService(
            ExamAttemptRepository attemptRepository,
            ExamService examService,
            QuestionService questionService) {
        this.attemptRepository = attemptRepository;
        this.examService = examService;
        this.questionService = questionService;
    }

    /**
     * Starts a new exam attempt or resumes an existing IN_PROGRESS attempt.
     * Enforces PUBLISHED status, class enrollment, schedule window, and single-attempt limit.
     */
    public ExamAttempt startOrResumeAttempt(String examId, Student student) {
        Exam exam = examService.requireById(examId);
        if (!"PUBLISHED".equals(exam.getStatus())) {
            throw ApiException.badRequest("EXAM_NOT_AVAILABLE", "This exam is not currently published.");
        }
        if (!student.getStudentClass().equals(exam.getClassId())) {
            throw ApiException.forbidden("You are not enrolled in the class for this exam.");
        }

        LocalDateTime now = LocalDateTime.now();
        if (exam.getStartTime() != null && now.isBefore(exam.getStartTime())) {
            throw ApiException.badRequest("EXAM_NOT_STARTED", "This exam has not started yet.");
        }
        if (exam.getEndTime() != null && now.isAfter(exam.getEndTime())) {
            throw ApiException.badRequest("EXAM_ENDED", "This exam has already ended.");
        }

        Optional<ExamAttempt> existing = attemptRepository.findByExamIdAndStudentIdAndAttemptNumber(
                examId, student.getId(), 1);
        if (existing.isPresent()) {
            ExamAttempt attempt = existing.get();
            if ("IN_PROGRESS".equals(attempt.getStatus())) {
                if (attempt.getDeadline() != null && now.isAfter(attempt.getDeadline())) {
                    return finalizeAttempt(attempt, now);
                }
                return attempt;
            }
            throw ApiException.conflict("ATTEMPT_ALREADY_SUBMITTED",
                    "You have already completed your attempt for this exam.");
        }

        ExamAttempt attempt = new ExamAttempt();
        attempt.setSchoolId(TenantContext.getSchoolId());
        attempt.setExamId(examId);
        attempt.setStudentId(student.getId());
        attempt.setAttemptNumber(1);
        attempt.setStartedAt(now);
        attempt.setDeadline(exam.getEndTime() != null ? exam.getEndTime() : now.plusHours(2));
        attempt.setLastSavedAt(now);
        attempt.setStatus("IN_PROGRESS");
        attempt.setMaxScore(exam.getTotalMarks());
        return attemptRepository.save(attempt);
    }

    /**
     * Autosaves answers for an IN_PROGRESS attempt.
     * Rejects writes after submission or server-authoritative deadline expiry.
     */
    public ExamAttempt saveAnswers(String attemptId, String studentId, Map<String, String> answers) {
        ExamAttempt attempt = requireById(attemptId);
        if (!attempt.getStudentId().equals(studentId)) {
            throw ApiException.forbidden("You may only update your own exam attempt.");
        }
        if (!"IN_PROGRESS".equals(attempt.getStatus())) {
            throw ApiException.conflict("ATTEMPT_NOT_EDITABLE", "Submitted attempts cannot be modified.");
        }

        LocalDateTime now = LocalDateTime.now();
        if (attempt.getDeadline() != null && now.isAfter(attempt.getDeadline())) {
            finalizeAttempt(attempt, now);
            throw ApiException.badRequest("ATTEMPT_EXPIRED", "Exam time has expired; your attempt has been finalized.");
        }

        if (answers != null) {
            attempt.getAnswers().putAll(answers);
        }
        attempt.setLastSavedAt(now);
        return attemptRepository.save(attempt);
    }

    /**
     * Submits an attempt and runs deterministic auto-grading for MCQ and TRUE_FALSE questions.
     */
    public ExamAttempt submitAttempt(String attemptId, String studentId) {
        ExamAttempt attempt = requireById(attemptId);
        if (!attempt.getStudentId().equals(studentId)) {
            throw ApiException.forbidden("You may only submit your own exam attempt.");
        }
        if (!"IN_PROGRESS".equals(attempt.getStatus())) {
            return attempt; // Idempotent retry
        }
        return finalizeAttempt(attempt, LocalDateTime.now());
    }

    private ExamAttempt finalizeAttempt(ExamAttempt attempt, LocalDateTime now) {
        List<Question> questions = questionService.getQuestionsByExam(attempt.getExamId());
        Map<String, Integer> scores = new HashMap<>(attempt.getQuestionScores());
        boolean hasManualQuestions = false;
        int total = 0;

        for (Question q : questions) {
            String type = q.getQuestionType() != null ? q.getQuestionType().toUpperCase() : "MCQ";
            if ("MCQ".equals(type) || "TRUE_FALSE".equals(type)) {
                String studentAns = attempt.getAnswers().get(q.getId());
                int qMarks = q.getMarks() != null ? q.getMarks() : 0;
                boolean correct = studentAns != null && q.getCorrectAnswer() != null
                        && studentAns.trim().equalsIgnoreCase(q.getCorrectAnswer().trim());
                int awarded = correct ? qMarks : 0;
                scores.put(q.getId(), awarded);
                total += awarded;
            } else {
                hasManualQuestions = true;
            }
        }

        attempt.setQuestionScores(scores);
        attempt.setTotalScore(total);
        attempt.setSubmittedAt(now);
        attempt.setStatus(hasManualQuestions ? "SUBMITTED" : "GRADED");
        return attemptRepository.save(attempt);
    }

    /**
     * Manual grading by authorized teacher/admin for essay/short-answer or score adjustments.
     */
    public ExamAttempt gradeAttempt(
            String attemptId,
            Map<String, Integer> questionScores,
            Map<String, String> questionFeedback,
            String teacherFeedback,
            String gradedBy) {
        ExamAttempt attempt = requireById(attemptId);
        if ("PUBLISHED".equals(attempt.getStatus())) {
            throw ApiException.conflict("RESULTS_ALREADY_PUBLISHED",
                    "Published exam results cannot be modified directly.");
        }
        if ("IN_PROGRESS".equals(attempt.getStatus())) {
            throw ApiException.badRequest("ATTEMPT_IN_PROGRESS", "Cannot grade an in-progress attempt.");
        }

        List<Question> questions = questionService.getQuestionsByExam(attempt.getExamId());
        Map<String, Question> byId = new HashMap<>();
        for (Question q : questions) {
            byId.put(q.getId(), q);
        }

        if (questionScores != null) {
            for (Map.Entry<String, Integer> entry : questionScores.entrySet()) {
                Question q = byId.get(entry.getKey());
                int max = q != null && q.getMarks() != null ? q.getMarks() : 100;
                int val = entry.getValue() != null ? entry.getValue() : 0;
                if (val < 0 || val > max) {
                    throw ApiException.badRequest("INVALID_SCORE",
                            "Score for question " + entry.getKey() + " must be between 0 and " + max);
                }
                attempt.getQuestionScores().put(entry.getKey(), val);
            }
        }

        if (questionFeedback != null) {
            attempt.getQuestionFeedback().putAll(questionFeedback);
        }
        if (teacherFeedback != null) {
            attempt.setTeacherFeedback(teacherFeedback.trim());
        }

        int total = attempt.getQuestionScores().values().stream().mapToInt(Integer::intValue).sum();
        attempt.setTotalScore(total);
        attempt.setGradedBy(gradedBy);
        attempt.setGradedAt(LocalDateTime.now());
        attempt.setStatus("GRADED");
        return attemptRepository.save(attempt);
    }

    /**
     * Idempotent publication of all GRADED attempts for an exam.
     */
    public int publishExamResults(String examId, String publishedBy) {
        examService.requireById(examId);
        List<ExamAttempt> attempts = attemptRepository.findByExamIdOrderBySubmittedAtDesc(examId);
        List<ExamAttempt> toPublish = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();

        for (ExamAttempt attempt : attempts) {
            if ("GRADED".equals(attempt.getStatus())) {
                attempt.setStatus("PUBLISHED");
                attempt.setPublishedAt(now);
                attempt.setPublishedBy(publishedBy);
                toPublish.add(attempt);
            }
        }
        if (!toPublish.isEmpty()) {
            attemptRepository.saveAll(toPublish);
        }
        return toPublish.size();
    }

    public List<ExamAttempt> getAttemptsByExam(String examId) {
        return attemptRepository.findByExamIdOrderBySubmittedAtDesc(examId);
    }

    public List<ExamAttempt> getPublishedAttemptsForStudent(String studentId) {
        return attemptRepository.findByStudentIdAndStatusOrderByPublishedAtDesc(studentId, "PUBLISHED");
    }

    public List<ExamAttempt> getMyAttempts(String studentId) {
        return attemptRepository.findByStudentIdOrderByStartedAtDesc(studentId);
    }

    public ExamAttempt requireById(String id) {
        String schoolId = TenantContext.getSchoolId();
        if (schoolId != null) {
            return attemptRepository.findByIdAndSchoolId(id, schoolId)
                    .orElseThrow(() -> ApiException.notFound("ExamAttempt"));
        }
        return attemptRepository.findById(id).orElseThrow(() -> ApiException.notFound("ExamAttempt"));
    }
}
