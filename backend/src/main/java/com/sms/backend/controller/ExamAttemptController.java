package com.sms.backend.controller;

import java.util.List;
import java.util.Map;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sms.backend.model.Exam;
import com.sms.backend.model.ExamAttempt;
import com.sms.backend.model.Student;
import com.sms.backend.security.AcademicAccessService;
import com.sms.backend.service.ExamAttemptService;
import com.sms.backend.service.ExamService;

@RestController
@RequestMapping("/api/exam-attempts")
public class ExamAttemptController {

    private final ExamAttemptService attemptService;
    private final ExamService examService;
    private final AcademicAccessService accessService;

    public ExamAttemptController(
            ExamAttemptService attemptService,
            ExamService examService,
            AcademicAccessService accessService) {
        this.attemptService = attemptService;
        this.examService = examService;
        this.accessService = accessService;
    }

    @PostMapping("/exam/{examId}/start")
    public ExamAttempt startAttempt(@PathVariable String examId, Authentication authentication) {
        Student student = accessService.currentStudent(authentication);
        return attemptService.startOrResumeAttempt(examId, student);
    }

    @PutMapping("/{attemptId}/answers")
    public ExamAttempt saveAnswers(
            @PathVariable String attemptId,
            @RequestBody Map<String, String> answers,
            Authentication authentication) {
        Student student = accessService.currentStudent(authentication);
        return attemptService.saveAnswers(attemptId, student.getId(), answers);
    }

    @PostMapping("/{attemptId}/submit")
    public ExamAttempt submitAttempt(@PathVariable String attemptId, Authentication authentication) {
        Student student = accessService.currentStudent(authentication);
        return attemptService.submitAttempt(attemptId, student.getId());
    }

    @GetMapping("/mine")
    public List<ExamAttempt> myAttempts(Authentication authentication) {
        Student student = accessService.currentStudent(authentication);
        return attemptService.getMyAttempts(student.getId());
    }

    @GetMapping("/student/{studentId}/published")
    public List<ExamAttempt> publishedByStudent(
            @PathVariable String studentId,
            Authentication authentication) {
        accessService.requireStudentAccess(authentication, studentId);
        return attemptService.getPublishedAttemptsForStudent(studentId);
    }

    @GetMapping("/exam/{examId}")
    public List<ExamAttempt> byExam(@PathVariable String examId, Authentication authentication) {
        Exam exam = examService.requireById(examId);
        authorizeTeacherOrAdmin(authentication, exam);
        return attemptService.getAttemptsByExam(examId);
    }

    public record GradeAttemptRequest(
            Map<String, Integer> questionScores,
            Map<String, String> questionFeedback,
            String teacherFeedback
    ) {}

    @PatchMapping("/{attemptId}/grade")
    public ExamAttempt gradeAttempt(
            @PathVariable String attemptId,
            @RequestBody GradeAttemptRequest request,
            Authentication authentication) {
        ExamAttempt attempt = attemptService.requireById(attemptId);
        Exam exam = examService.requireById(attempt.getExamId());
        authorizeTeacherOrAdmin(authentication, exam);
        return attemptService.gradeAttempt(
                attemptId,
                request.questionScores(),
                request.questionFeedback(),
                request.teacherFeedback(),
                authentication.getName()
        );
    }

    @PostMapping("/exam/{examId}/publish")
    public Map<String, Object> publishResults(@PathVariable String examId, Authentication authentication) {
        Exam exam = examService.requireById(examId);
        authorizeTeacherOrAdmin(authentication, exam);
        int publishedCount = attemptService.publishExamResults(examId, authentication.getName());
        return Map.of("examId", examId, "publishedCount", publishedCount);
    }

    private void authorizeTeacherOrAdmin(Authentication authentication, Exam exam) {
        if (accessService.hasAuthority(authentication, "ADMIN")) {
            return;
        }
        accessService.requireTeacherClass(authentication, exam.getClassId());
        accessService.requireTeacherSubject(authentication, exam.getSubject());
    }
}
