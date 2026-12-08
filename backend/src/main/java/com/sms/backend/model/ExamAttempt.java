package com.sms.backend.model;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * Persisted student examination attempt with server-authoritative timing,
 * autosaved answers, deterministic auto-grading, manual grading, and publication state.
 */
@Document(collection = "exam_attempts")
@CompoundIndex(name = "idx_exam_student_attempt", def = "{'examId': 1, 'studentId': 1, 'attemptNumber': 1}", unique = true)
public class ExamAttempt {
    @Id
    private String id;

    @Indexed
    private String schoolId;

    @Indexed
    private String examId;

    @Indexed
    private String studentId;

    private int attemptNumber = 1;
    private LocalDateTime startedAt;
    private LocalDateTime deadline;
    private LocalDateTime lastSavedAt;
    private LocalDateTime submittedAt;

    /** IN_PROGRESS, SUBMITTED, GRADED, PUBLISHED */
    @Indexed
    private String status = "IN_PROGRESS";

    private Map<String, String> answers = new HashMap<>();
    private Map<String, Integer> questionScores = new HashMap<>();
    private Map<String, String> questionFeedback = new HashMap<>();

    private Integer totalScore;
    private Integer maxScore;
    private String teacherFeedback;
    private String gradedBy;
    private LocalDateTime gradedAt;
    private String publishedBy;
    private LocalDateTime publishedAt;

    @Version
    private Long version;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getExamId() { return examId; }
    public void setExamId(String examId) { this.examId = examId; }

    public String getStudentId() { return studentId; }
    public void setStudentId(String studentId) { this.studentId = studentId; }

    public int getAttemptNumber() { return attemptNumber; }
    public void setAttemptNumber(int attemptNumber) { this.attemptNumber = attemptNumber; }

    public LocalDateTime getStartedAt() { return startedAt; }
    public void setStartedAt(LocalDateTime startedAt) { this.startedAt = startedAt; }

    public LocalDateTime getDeadline() { return deadline; }
    public void setDeadline(LocalDateTime deadline) { this.deadline = deadline; }

    public LocalDateTime getLastSavedAt() { return lastSavedAt; }
    public void setLastSavedAt(LocalDateTime lastSavedAt) { this.lastSavedAt = lastSavedAt; }

    public LocalDateTime getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(LocalDateTime submittedAt) { this.submittedAt = submittedAt; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Map<String, String> getAnswers() { return answers; }
    public void setAnswers(Map<String, String> answers) {
        this.answers = answers != null ? answers : new HashMap<>();
    }

    public Map<String, Integer> getQuestionScores() { return questionScores; }
    public void setQuestionScores(Map<String, Integer> questionScores) {
        this.questionScores = questionScores != null ? questionScores : new HashMap<>();
    }

    public Map<String, String> getQuestionFeedback() { return questionFeedback; }
    public void setQuestionFeedback(Map<String, String> questionFeedback) {
        this.questionFeedback = questionFeedback != null ? questionFeedback : new HashMap<>();
    }

    public Integer getTotalScore() { return totalScore; }
    public void setTotalScore(Integer totalScore) { this.totalScore = totalScore; }

    public Integer getMaxScore() { return maxScore; }
    public void setMaxScore(Integer maxScore) { this.maxScore = maxScore; }

    public String getTeacherFeedback() { return teacherFeedback; }
    public void setTeacherFeedback(String teacherFeedback) { this.teacherFeedback = teacherFeedback; }

    public String getGradedBy() { return gradedBy; }
    public void setGradedBy(String gradedBy) { this.gradedBy = gradedBy; }

    public LocalDateTime getGradedAt() { return gradedAt; }
    public void setGradedAt(LocalDateTime gradedAt) { this.gradedAt = gradedAt; }

    public String getPublishedBy() { return publishedBy; }
    public void setPublishedBy(String publishedBy) { this.publishedBy = publishedBy; }

    public LocalDateTime getPublishedAt() { return publishedAt; }
    public void setPublishedAt(LocalDateTime publishedAt) { this.publishedAt = publishedAt; }

    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }

    public String getSchoolId() { return schoolId; }
    public void setSchoolId(String schoolId) { this.schoolId = schoolId; }
}
