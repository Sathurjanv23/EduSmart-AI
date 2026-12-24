package com.sms.backend.controller;

import com.sms.backend.dto.LearningAnalyticsResponse;
import com.sms.backend.dto.LearningGoalRequest;
import com.sms.backend.dto.StudyActivityRequest;
import com.sms.backend.dto.StudyAssistantRequest;
import com.sms.backend.dto.StudyAssistantResponse;
import com.sms.backend.model.LearningGoal;
import com.sms.backend.model.LearningPlan;
import com.sms.backend.model.StudyActivity;
import com.sms.backend.security.AcademicAccessService;
import com.sms.backend.service.LearningPlanService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/learning-plans")
public class LearningPlanController {

    private final LearningPlanService learningPlanService;
    private final AcademicAccessService accessService;

    public LearningPlanController(
            LearningPlanService learningPlanService,
            AcademicAccessService accessService) {
        this.learningPlanService = learningPlanService;
        this.accessService = accessService;
    }

    @PostMapping("/students/{studentId}/generate")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER', 'STUDENT')")
    public ResponseEntity<LearningPlan> generatePlan(
            @PathVariable String studentId,
            @RequestParam(defaultValue = "6") int weeklyHours,
            Authentication authentication) {
        accessService.requireStudentAccess(authentication, studentId);
        return ResponseEntity.ok(learningPlanService.generatePlan(studentId, weeklyHours));
    }

    @GetMapping("/students/{studentId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER', 'STUDENT', 'PARENT')")
    public ResponseEntity<List<LearningPlan>> getPlans(
            @PathVariable String studentId,
            Authentication authentication) {
        accessService.requireStudentAccess(authentication, studentId);
        return ResponseEntity.ok(learningPlanService.getPlansForStudent(studentId));
    }

    @PatchMapping("/{planId}/weekly-hours")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER', 'STUDENT')")
    public ResponseEntity<LearningPlan> updateWeeklyHours(
            @PathVariable String planId,
            @RequestParam int weeklyHours,
            Authentication authentication) {
        LearningPlan existing = learningPlanService.getPlanById(planId);
        accessService.requireStudentAccess(authentication, existing.getStudentId());
        return ResponseEntity.ok(learningPlanService.updateWeeklyHours(planId, weeklyHours));
    }

    @PostMapping("/students/{studentId}/goals")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER', 'STUDENT')")
    public ResponseEntity<LearningGoal> createGoal(
            @PathVariable String studentId,
            @Valid @RequestBody LearningGoalRequest request,
            Authentication authentication) {
        accessService.requireStudentAccess(authentication, studentId);
        return ResponseEntity.ok(learningPlanService.createGoal(studentId, request));
    }

    @GetMapping("/students/{studentId}/goals")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER', 'STUDENT', 'PARENT')")
    public ResponseEntity<List<LearningGoal>> getGoals(
            @PathVariable String studentId,
            Authentication authentication) {
        accessService.requireStudentAccess(authentication, studentId);
        return ResponseEntity.ok(learningPlanService.getGoalsForStudent(studentId));
    }

    @PostMapping("/students/{studentId}/activities")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER', 'STUDENT')")
    public ResponseEntity<StudyActivity> createActivity(
            @PathVariable String studentId,
            @Valid @RequestBody StudyActivityRequest request,
            Authentication authentication) {
        accessService.requireStudentAccess(authentication, studentId);
        return ResponseEntity.ok(learningPlanService.createActivity(studentId, request));
    }

    @GetMapping("/students/{studentId}/activities")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER', 'STUDENT', 'PARENT')")
    public ResponseEntity<List<StudyActivity>> getActivities(
            @PathVariable String studentId,
            Authentication authentication) {
        accessService.requireStudentAccess(authentication, studentId);
        return ResponseEntity.ok(learningPlanService.getActivitiesForStudent(studentId));
    }

    @PatchMapping("/activities/{activityId}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER', 'STUDENT')")
    public ResponseEntity<StudyActivity> updateActivityStatus(
            @PathVariable String activityId,
            @RequestParam String status,
            Authentication authentication) {
        StudyActivity existing = learningPlanService.getActivityById(activityId);
        accessService.requireStudentAccess(authentication, existing.getStudentId());
        return ResponseEntity.ok(learningPlanService.updateActivityStatus(activityId, status));
    }

    @PatchMapping("/goals/{goalId}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER', 'STUDENT')")
    public ResponseEntity<LearningGoal> updateGoalStatus(
            @PathVariable String goalId,
            @RequestParam String status,
            Authentication authentication) {
        LearningGoal existing = learningPlanService.getGoalById(goalId);
        accessService.requireStudentAccess(authentication, existing.getStudentId());
        return ResponseEntity.ok(learningPlanService.updateGoalStatus(goalId, status));
    }

    @PatchMapping("/activities/{activityId}/reschedule")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER', 'STUDENT')")
    public ResponseEntity<StudyActivity> rescheduleActivity(
            @PathVariable String activityId,
            @RequestParam java.time.LocalDate scheduledDate,
            Authentication authentication) {
        StudyActivity existing = learningPlanService.getActivityById(activityId);
        accessService.requireStudentAccess(authentication, existing.getStudentId());
        return ResponseEntity.ok(learningPlanService.rescheduleActivity(activityId, scheduledDate));
    }

    @DeleteMapping("/goals/{goalId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER', 'STUDENT')")
    public ResponseEntity<Void> deleteGoal(
            @PathVariable String goalId,
            Authentication authentication) {
        LearningGoal existing = learningPlanService.getGoalById(goalId);
        accessService.requireStudentAccess(authentication, existing.getStudentId());
        learningPlanService.deleteGoal(goalId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/activities/{activityId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER', 'STUDENT')")
    public ResponseEntity<Void> deleteActivity(
            @PathVariable String activityId,
            Authentication authentication) {
        StudyActivity existing = learningPlanService.getActivityById(activityId);
        accessService.requireStudentAccess(authentication, existing.getStudentId());
        learningPlanService.deleteActivity(activityId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/students/{studentId}/assistant")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER', 'STUDENT')")
    public ResponseEntity<StudyAssistantResponse> askAssistant(
            @PathVariable String studentId,
            @Valid @RequestBody StudyAssistantRequest request,
            Authentication authentication) {
        accessService.requireStudentAccess(authentication, studentId);
        return ResponseEntity.ok(learningPlanService.askStudyAssistant(studentId, request));
    }

    @GetMapping("/school/analytics")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<LearningAnalyticsResponse> getSchoolLearningAnalytics() {
        return ResponseEntity.ok(learningPlanService.getSchoolLearningAnalytics());
    }
}
