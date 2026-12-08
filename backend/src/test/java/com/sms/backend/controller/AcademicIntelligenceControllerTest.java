package com.sms.backend.controller;

import com.sms.backend.dto.AcademicInsightResponse;
import com.sms.backend.model.AcademicRiskLevel;
import com.sms.backend.security.AcademicAccessService;
import com.sms.backend.service.PerformanceIntelligenceService;
import com.sms.backend.service.StudentInterventionService;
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
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AcademicIntelligenceControllerTest {

    @Mock private PerformanceIntelligenceService intelligenceService;
    @Mock private StudentInterventionService interventionService;
    @Mock private AcademicAccessService accessService;

    private AcademicIntelligenceController controller;

    @BeforeEach
    void setUp() {
        controller = new AcademicIntelligenceController(intelligenceService, interventionService, accessService);
    }

    @Test
    void getStudentInsightsEnforcesAccessCheckAndReturnsInsights() {
        Authentication auth = new TestingAuthenticationToken("student@schoola.edu", "pw", "ROLE_STUDENT");
        AcademicInsightResponse insight = new AcademicInsightResponse(
                "stu-1", "Alice", "school-a", "10-A", 82.0, 95.0,
                3, 10, Map.of("Math", 82.0), AcademicRiskLevel.NO_WARNING,
                List.of(), List.of("Maintain consistency"), "COMPLETE", "Good", Instant.now());

        when(intelligenceService.evaluateStudent("stu-1")).thenReturn(insight);

        ResponseEntity<AcademicInsightResponse> response = controller.getStudentInsights("stu-1", auth);

        assertEquals(200, response.getStatusCode().value());
        assertNotNull(response.getBody());
        assertEquals("stu-1", response.getBody().studentId());
        verify(accessService).requireStudentAccess(auth, "stu-1");
    }

    @Test
    void getStudentInterventionsRedactsPrivateNotesForStudent() {
        Authentication auth = new TestingAuthenticationToken("student@schoola.edu", "pw", "ROLE_STUDENT");
        when(accessService.hasAuthority(auth, "ADMIN")).thenReturn(false);
        when(accessService.hasAuthority(auth, "TEACHER")).thenReturn(false);
        when(interventionService.getInterventionsForStudent("stu-1", false)).thenReturn(List.of());

        ResponseEntity<?> response = controller.getStudentInterventions("stu-1", auth);

        assertEquals(200, response.getStatusCode().value());
        verify(accessService).requireStudentAccess(auth, "stu-1");
        verify(interventionService).getInterventionsForStudent("stu-1", false);
    }
}
