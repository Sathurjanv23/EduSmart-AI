package com.sms.backend.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "learning_plans")
@CompoundIndex(name = "idx_learning_plan_school_student_generated", def = "{'schoolId': 1, 'studentId': 1, 'generatedAt': -1}")
public class LearningPlan {
    @Id
    private String id;
    @Indexed
    private String schoolId;
    @Indexed
    private String studentId;
    private String title;
    private List<String> subjectPriorities = new ArrayList<>();
    private int weeklyHoursTarget = 6;
    private String status = "ACTIVE"; // ACTIVE, ARCHIVED
    private String dataCompleteness;
    private String algorithmVersion = "1.0.0";
    private Instant generatedAt;
    private Instant updatedAt;

    public LearningPlan() {
        this.generatedAt = Instant.now();
        this.updatedAt = Instant.now();
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getSchoolId() { return schoolId; }
    public void setSchoolId(String schoolId) { this.schoolId = schoolId; }
    public String getStudentId() { return studentId; }
    public void setStudentId(String studentId) { this.studentId = studentId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public List<String> getSubjectPriorities() { return subjectPriorities; }
    public void setSubjectPriorities(List<String> subjectPriorities) { this.subjectPriorities = subjectPriorities; }
    public int getWeeklyHoursTarget() { return weeklyHoursTarget; }
    public void setWeeklyHoursTarget(int weeklyHoursTarget) { this.weeklyHoursTarget = weeklyHoursTarget; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getDataCompleteness() { return dataCompleteness; }
    public void setDataCompleteness(String dataCompleteness) { this.dataCompleteness = dataCompleteness; }
    public String getAlgorithmVersion() { return algorithmVersion; }
    public void setAlgorithmVersion(String algorithmVersion) { this.algorithmVersion = algorithmVersion; }
    public Instant getGeneratedAt() { return generatedAt; }
    public void setGeneratedAt(Instant generatedAt) { this.generatedAt = generatedAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
