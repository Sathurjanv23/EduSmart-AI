package com.sms.backend.security;

import com.sms.backend.dto.AcademicInsightResponse;
import com.sms.backend.dto.StudyAssistantRequest;
import com.sms.backend.dto.StudyAssistantResponse;
import com.sms.backend.exception.ApiException;
import com.sms.backend.model.AcademicRiskLevel;
import com.sms.backend.model.LearningGoal;
import com.sms.backend.model.LearningPlan;
import com.sms.backend.repository.LearningGoalRepository;
import com.sms.backend.repository.LearningPlanRepository;
import com.sms.backend.repository.StudyActivityRepository;
import com.sms.backend.service.LearningPlanService;
import com.sms.backend.service.PerformanceIntelligenceService;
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
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TwoSchoolLearningPlanSecurityTest {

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
    void schoolACannotModifySchoolBStudyActivity() {
        TenantContext.setSchoolId("school-a");
        when(activityRepository.findByIdAndSchoolId("act-school-b", "school-a"))
                .thenReturn(Optional.empty());

        assertThrows(ApiException.class,
                () -> learningPlanService.updateActivityStatus("act-school-b", "COMPLETED"));
        verify(activityRepository).findByIdAndSchoolId("act-school-b", "school-a");
        verify(activityRepository, never()).findById("act-school-b");
    }

    @Test
    void plansAndGoalsScopeToActiveTenant() {
        TenantContext.setSchoolId("school-a");
        LearningPlan plan = new LearningPlan();
        plan.setId("plan-a");
        plan.setSchoolId("school-a");
        when(planRepository.findByStudentIdAndSchoolIdOrderByGeneratedAtDesc("stu-1", "school-a"))
                .thenReturn(List.of(plan));

        LearningGoal goal = new LearningGoal();
        goal.setId("goal-a");
        goal.setSchoolId("school-a");
        when(goalRepository.findByStudentIdAndSchoolIdOrderByCreatedAtDesc("stu-1", "school-a"))
                .thenReturn(List.of(goal));

        assertEquals(1, learningPlanService.getPlansForStudent("stu-1").size());
        assertEquals(1, learningPlanService.getGoalsForStudent("stu-1").size());
        verify(planRepository, never()).findByStudentIdOrderByGeneratedAtDesc("stu-1");
        verify(goalRepository, never()).findByStudentIdOrderByCreatedAtDesc("stu-1");
    }

    @Test
    void studyAssistantScopesGoalsToActiveTenant() {
        TenantContext.setSchoolId("school-a");
        AcademicInsightResponse insight = new AcademicInsightResponse(
                "stu-1", "Alice", "school-a", "10-A", 75.0, 92.0,
                2, 10, Map.of("Math", 75.0), AcademicRiskLevel.NO_WARNING,
                List.of(), List.of("Keep practicing"), "COMPLETE", "On track.", Instant.now());
        when(intelligenceService.evaluateStudent("stu-1")).thenReturn(insight);
        when(goalRepository.findByStudentIdAndSchoolIdOrderByCreatedAtDesc("stu-1", "school-a"))
                .thenReturn(List.of());

        StudyAssistantResponse response = learningPlanService.askStudyAssistant(
                "stu-1", new StudyAssistantRequest("Calculus"));

        assertEquals("RULE_BASED_GUIDANCE", response.mode());
        verify(goalRepository).findByStudentIdAndSchoolIdOrderByCreatedAtDesc("stu-1", "school-a");
    }
}
