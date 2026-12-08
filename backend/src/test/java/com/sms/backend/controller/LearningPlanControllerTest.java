package com.sms.backend.controller;

import com.sms.backend.dto.StudyAssistantRequest;
import com.sms.backend.dto.StudyAssistantResponse;
import com.sms.backend.model.LearningPlan;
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
}
