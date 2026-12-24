package com.sms.backend.service;

import com.sms.backend.dto.AcademicInsightResponse;
import com.sms.backend.dto.StudyActivityRequest;
import com.sms.backend.dto.StudyAssistantRequest;
import com.sms.backend.dto.StudyAssistantResponse;
import com.sms.backend.exception.ApiException;
import com.sms.backend.model.AcademicRiskLevel;
import com.sms.backend.model.LearningGoal;
import com.sms.backend.model.LearningPlan;
import com.sms.backend.model.StudyActivity;
import com.sms.backend.repository.LearningGoalRepository;
import com.sms.backend.repository.LearningPlanRepository;
import com.sms.backend.repository.StudyActivityRepository;
import com.sms.backend.security.TenantContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LearningPlanServiceTest {

    @Mock private LearningPlanRepository planRepository;
    @Mock private LearningGoalRepository goalRepository;
    @Mock private StudyActivityRepository activityRepository;
    @Mock private PerformanceIntelligenceService intelligenceService;

    private LearningPlanService learningPlanService;

    @BeforeEach
    void setUp() {
        learningPlanService = new LearningPlanService(
                planRepository, goalRepository, activityRepository, intelligenceService);
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void generatePlanOrdersSubjectsByLowestAverageFirst() {
        AcademicInsightResponse insight = new AcademicInsightResponse(
                "stu-1", "Alice", "school-a", "10-A", 65.0, 90.0,
                2, 10, Map.of("Science", 80.0, "Math", 50.0), AcademicRiskLevel.MONITOR,
                List.of("Moderate average"), List.of("Practice Math"), "COMPLETE", "Monitor Math", Instant.now());

        when(intelligenceService.evaluateStudent("stu-1")).thenReturn(insight);
        when(planRepository.save(any(LearningPlan.class))).thenAnswer(inv -> {
            LearningPlan p = inv.getArgument(0);
            p.setId("plan-1");
            return p;
        });
        when(activityRepository.save(any(StudyActivity.class))).thenAnswer(inv -> inv.getArgument(0));

        LearningPlan plan = learningPlanService.generatePlan("stu-1", 8);

        assertEquals("plan-1", plan.getId());
        assertEquals(List.of("Math", "Science"), plan.getSubjectPriorities());
        verify(activityRepository, times(2)).save(any(StudyActivity.class));
    }

    @Test
    void updateActivityStatusBlocksCrossTenantAccess() {
        TenantContext.setSchoolId("school-a");
        when(activityRepository.findByIdAndSchoolId("act-b", "school-a")).thenReturn(Optional.empty());

        assertThrows(ApiException.class, () -> learningPlanService.updateActivityStatus("act-b", "COMPLETED"));
        verify(activityRepository).findByIdAndSchoolId("act-b", "school-a");
        verify(activityRepository, never()).findById("act-b");
    }

    @Test
    void askStudyAssistantReturnsRuleBasedGuidance() {
        AcademicInsightResponse insight = new AcademicInsightResponse(
                "stu-1", "Alice", "school-a", "10-A", 70.0, 90.0,
                1, 5, Map.of(), AcademicRiskLevel.NO_WARNING,
                List.of(), List.of("Review algebra"), "COMPLETE", "On track.", Instant.now());

        when(intelligenceService.evaluateStudent("stu-1")).thenReturn(insight);
        when(goalRepository.findByStudentIdOrderByCreatedAtDesc("stu-1")).thenReturn(List.of());

        StudyAssistantResponse response = learningPlanService.askStudyAssistant(
                "stu-1", new StudyAssistantRequest("Quadratic equations"));

        assertEquals("RULE_BASED_GUIDANCE", response.mode());
        assertFalse(response.suggestedSteps().isEmpty());
    }

    @Test
    void askStudyAssistantRejectsBlankPrompt() {
        assertThrows(ApiException.class, () -> learningPlanService.askStudyAssistant(
                "stu-1", new StudyAssistantRequest("   ")));
    }

    @Test
    void generatePlanSupersedesPreviousActivePlanAndPreservesCompletedActivities() {
        AcademicInsightResponse insight = new AcademicInsightResponse(
                "stu-1", "Alice", "school-a", "10-A", 65.0, 88.0,
                1, 5, Map.of("Math", 52.0, "Science", 78.0), AcademicRiskLevel.NO_WARNING,
                List.of(), List.of("Focus on Math"), "COMPLETE", "Needs math support.", Instant.now());

        LearningPlan oldPlan = new LearningPlan();
        oldPlan.setId("plan-old");
        oldPlan.setStudentId("stu-1");
        oldPlan.setStatus("ACTIVE");

        StudyActivity completedMath = new StudyActivity();
        completedMath.setId("act-done");
        completedMath.setSubject("Math");
        completedMath.setStatus("COMPLETED");

        when(intelligenceService.evaluateStudent("stu-1")).thenReturn(insight);
        when(planRepository.findByStudentIdOrderByGeneratedAtDesc("stu-1")).thenReturn(List.of(oldPlan));
        when(activityRepository.findByStudentIdOrderByScheduledDateAsc("stu-1")).thenReturn(List.of(completedMath));
        when(planRepository.save(any(LearningPlan.class))).thenAnswer(inv -> inv.getArgument(0));
        when(activityRepository.save(any(StudyActivity.class))).thenAnswer(inv -> inv.getArgument(0));

        LearningPlan regenerated = learningPlanService.generatePlan("stu-1", 6);

        assertEquals("ACTIVE", regenerated.getStatus());
        assertEquals("SUPERSEDED", oldPlan.getStatus());
        verify(activityRepository, times(1)).save(any(StudyActivity.class));
    }

    @Test
    void updateGoalStatusBlocksCrossTenantAccess() {
        TenantContext.setSchoolId("school-a");
        when(goalRepository.findByIdAndSchoolId("goal-b", "school-a")).thenReturn(Optional.empty());

        assertThrows(ApiException.class, () -> learningPlanService.updateGoalStatus("goal-b", "COMPLETED"));
        verify(goalRepository).findByIdAndSchoolId("goal-b", "school-a");
        verify(goalRepository, never()).findById("goal-b");
    }

    @Test
    void updateActivityStatusRejectsUnsupportedStatus() {
        assertThrows(ApiException.class, () -> learningPlanService.updateActivityStatus("act-1", "HACKED"));
        verify(activityRepository, never()).save(any());
    }

    @Test
    void updateGoalStatusRejectsUnsupportedStatus() {
        assertThrows(ApiException.class, () -> learningPlanService.updateGoalStatus("goal-1", "INVALID_STATE"));
        verify(goalRepository, never()).save(any());
    }

    @Test
    void rescheduleActivityRejectsNullDate() {
        assertThrows(ApiException.class, () -> learningPlanService.rescheduleActivity("act-1", null));
        verify(activityRepository, never()).save(any());
    }

    @Test
    void getSchoolLearningAnalyticsUsesTenantScopedRepositoryQueries() {
        TenantContext.setSchoolId("school-a");
        LearningPlan plan = new LearningPlan();
        plan.setSchoolId("school-a");
        LearningGoal completedGoal = new LearningGoal();
        completedGoal.setSchoolId("school-a");
        completedGoal.setStatus("COMPLETED");
        StudyActivity completedAct = new StudyActivity();
        completedAct.setSchoolId("school-a");
        completedAct.setStatus("COMPLETED");

        when(planRepository.findBySchoolId("school-a")).thenReturn(List.of(plan));
        when(goalRepository.findBySchoolId("school-a")).thenReturn(List.of(completedGoal));
        when(activityRepository.findBySchoolId("school-a")).thenReturn(List.of(completedAct));

        var analytics = learningPlanService.getSchoolLearningAnalytics();

        assertEquals("school-a", analytics.schoolId());
        assertEquals(1, analytics.totalPlans());
        assertEquals(1, analytics.completedGoals());
        assertEquals(1, analytics.completedActivities());
        verify(planRepository, never()).findAll();
        verify(goalRepository, never()).findAll();
        verify(activityRepository, never()).findAll();
    }

    @Test
    void createActivitySavesTenantScopedCustomSession() {
        AcademicInsightResponse insight = new AcademicInsightResponse(
                "stu-1", "Alice", "school-a", "10-A", 75.0, 92.0,
                1, 5, Map.of(), AcademicRiskLevel.NO_WARNING,
                List.of(), List.of(), "COMPLETE", "On track.", Instant.now());
        when(intelligenceService.evaluateStudent("stu-1")).thenReturn(insight);
        when(activityRepository.save(any(StudyActivity.class))).thenAnswer(inv -> inv.getArgument(0));

        StudyActivity saved = learningPlanService.createActivity(
                "stu-1",
                new StudyActivityRequest("Physics", "Kinematics drills", "Prepare for quiz", java.time.LocalDate.of(2026, 12, 28), 60));

        assertEquals("school-a", saved.getSchoolId());
        assertEquals("stu-1", saved.getStudentId());
        assertEquals("Physics", saved.getSubject());
        assertEquals(60, saved.getEstimatedMinutes());
        assertEquals("PLANNED", saved.getStatus());
    }

    @Test
    void deleteGoalAndActivityRespectTenantIsolation() {
        TenantContext.setSchoolId("school-a");
        when(goalRepository.findByIdAndSchoolId("goal-b", "school-a")).thenReturn(Optional.empty());
        when(activityRepository.findByIdAndSchoolId("act-b", "school-a")).thenReturn(Optional.empty());

        assertThrows(ApiException.class, () -> learningPlanService.deleteGoal("goal-b"));
        assertThrows(ApiException.class, () -> learningPlanService.deleteActivity("act-b"));
        verify(goalRepository, never()).delete(any());
        verify(activityRepository, never()).delete(any());
    }

    @Test
    void updateWeeklyHoursValidatesRangeAndTenantIsolation() {
        assertThrows(ApiException.class, () -> learningPlanService.updateWeeklyHours("plan-1", 0));
        assertThrows(ApiException.class, () -> learningPlanService.updateWeeklyHours("plan-1", 41));

        TenantContext.setSchoolId("school-a");
        LearningPlan plan = new LearningPlan();
        plan.setId("plan-1");
        plan.setSchoolId("school-a");
        plan.setWeeklyHoursTarget(6);
        when(planRepository.findByIdAndSchoolId("plan-1", "school-a")).thenReturn(Optional.of(plan));
        when(planRepository.save(any(LearningPlan.class))).thenAnswer(inv -> inv.getArgument(0));

        LearningPlan updated = learningPlanService.updateWeeklyHours("plan-1", 10);
        assertEquals(10, updated.getWeeklyHoursTarget());
        verify(planRepository, never()).findById("plan-1");
    }
}
