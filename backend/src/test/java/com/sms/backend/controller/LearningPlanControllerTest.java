package com.sms.backend.controller;

import com.sms.backend.dto.StudyActivityRequest;
import com.sms.backend.dto.StudyAssistantRequest;
import com.sms.backend.dto.StudyAssistantResponse;
import com.sms.backend.exception.ApiException;
import com.sms.backend.model.LearningGoal;
import com.sms.backend.model.LearningPlan;
import com.sms.backend.model.StudyActivity;
import com.sms.backend.security.AcademicAccessService;
import com.sms.backend.service.LearningPlanService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.Authentication;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LearningPlanControllerTest {

    @Mock private LearningPlanService learningPlanService;
    @Mock private AcademicAccessService accessService;

    private LearningPlanController controller;

    @BeforeEach
    void setUp() {
        controller = new LearningPlanController(learningPlanService, accessService);
    }

    @Test
    void generatePlanEnforcesStudentAccess() {
        Authentication auth = new TestingAuthenticationToken("student@schoola.edu", "pw", "ROLE_STUDENT");
        LearningPlan plan = new LearningPlan();
        plan.setId("plan-1");
        when(learningPlanService.generatePlan("stu-1", 6)).thenReturn(plan);

        ResponseEntity<LearningPlan> response = controller.generatePlan("stu-1", 6, auth);

        assertEquals(200, response.getStatusCode().value());
        assertEquals("plan-1", response.getBody().getId());
        verify(accessService).requireStudentAccess(auth, "stu-1");
    }

    @Test
    void askAssistantEnforcesStudentAccess() {
        Authentication auth = new TestingAuthenticationToken("student@schoola.edu", "pw", "ROLE_STUDENT");
        StudyAssistantRequest req = new StudyAssistantRequest("Algebra");
        StudyAssistantResponse res = new StudyAssistantResponse(
                "stu-1", "Guidance", List.of("Step 1"), "RULE_BASED_GUIDANCE", Instant.now());
        when(learningPlanService.askStudyAssistant("stu-1", req)).thenReturn(res);

        ResponseEntity<StudyAssistantResponse> response = controller.askAssistant("stu-1", req, auth);

        assertEquals(200, response.getStatusCode().value());
        assertEquals("RULE_BASED_GUIDANCE", response.getBody().mode());
        verify(accessService).requireStudentAccess(auth, "stu-1");
    }

    @Test
    void updateActivityStatusBlocksCrossStudentIdor() {
        Authentication auth = new TestingAuthenticationToken("other@schoola.edu", "pw", "ROLE_STUDENT");
        StudyActivity existing = new StudyActivity();
        existing.setId("act-1");
        existing.setStudentId("stu-1");
        when(learningPlanService.getActivityById("act-1")).thenReturn(existing);
        doThrow(ApiException.forbidden("Access denied")).when(accessService).requireStudentAccess(auth, "stu-1");

        assertThrows(ApiException.class, () -> controller.updateActivityStatus("act-1", "COMPLETED", auth));
        verify(learningPlanService, never()).updateActivityStatus(any(), any());
    }

    @Test
    void updateGoalStatusBlocksCrossStudentIdor() {
        Authentication auth = new TestingAuthenticationToken("other@schoola.edu", "pw", "ROLE_STUDENT");
        LearningGoal existing = new LearningGoal();
        existing.setId("goal-1");
        existing.setStudentId("stu-1");
        when(learningPlanService.getGoalById("goal-1")).thenReturn(existing);
        doThrow(ApiException.forbidden("Access denied")).when(accessService).requireStudentAccess(auth, "stu-1");

        assertThrows(ApiException.class, () -> controller.updateGoalStatus("goal-1", "COMPLETED", auth));
        verify(learningPlanService, never()).updateGoalStatus(any(), any());
    }

    @Test
    void rescheduleActivityBlocksCrossStudentIdor() {
        Authentication auth = new TestingAuthenticationToken("other@schoola.edu", "pw", "ROLE_STUDENT");
        StudyActivity existing = new StudyActivity();
        existing.setId("act-1");
        existing.setStudentId("stu-1");
        when(learningPlanService.getActivityById("act-1")).thenReturn(existing);
        doThrow(ApiException.forbidden("Access denied")).when(accessService).requireStudentAccess(auth, "stu-1");

        assertThrows(ApiException.class, () -> controller.rescheduleActivity("act-1", LocalDate.of(2026, 12, 30), auth));
        verify(learningPlanService, never()).rescheduleActivity(any(), any());
    }

    @Test
    void createActivityEnforcesStudentAccess() {
        Authentication auth = new TestingAuthenticationToken("student@schoola.edu", "pw", "ROLE_STUDENT");
        StudyActivityRequest req = new StudyActivityRequest("Math", "Revision", "Practice", LocalDate.of(2026, 12, 29), 45);
        StudyActivity created = new StudyActivity();
        created.setId("act-9");
        when(learningPlanService.createActivity("stu-1", req)).thenReturn(created);

        ResponseEntity<StudyActivity> response = controller.createActivity("stu-1", req, auth);

        assertEquals(200, response.getStatusCode().value());
        assertEquals("act-9", response.getBody().getId());
        verify(accessService).requireStudentAccess(auth, "stu-1");
    }

    @Test
    void deleteGoalAndActivityBlockCrossStudentIdor() {
        Authentication auth = new TestingAuthenticationToken("other@schoola.edu", "pw", "ROLE_STUDENT");
        LearningGoal goal = new LearningGoal();
        goal.setId("goal-1");
        goal.setStudentId("stu-1");
        StudyActivity act = new StudyActivity();
        act.setId("act-1");
        act.setStudentId("stu-1");

        when(learningPlanService.getGoalById("goal-1")).thenReturn(goal);
        when(learningPlanService.getActivityById("act-1")).thenReturn(act);
        doThrow(ApiException.forbidden("Access denied")).when(accessService).requireStudentAccess(auth, "stu-1");

        assertThrows(ApiException.class, () -> controller.deleteGoal("goal-1", auth));
        assertThrows(ApiException.class, () -> controller.deleteActivity("act-1", auth));
        verify(learningPlanService, never()).deleteGoal(any());
        verify(learningPlanService, never()).deleteActivity(any());
    }

    @Test
    void updateWeeklyHoursBlocksCrossStudentIdor() {
        Authentication auth = new TestingAuthenticationToken("other@schoola.edu", "pw", "ROLE_STUDENT");
        LearningPlan plan = new LearningPlan();
        plan.setId("plan-1");
        plan.setStudentId("stu-1");
        when(learningPlanService.getPlanById("plan-1")).thenReturn(plan);
        doThrow(ApiException.forbidden("Access denied")).when(accessService).requireStudentAccess(auth, "stu-1");

        assertThrows(ApiException.class, () -> controller.updateWeeklyHours("plan-1", 10, auth));
        verify(learningPlanService, never()).updateWeeklyHours(any(), anyInt());
    }
}
