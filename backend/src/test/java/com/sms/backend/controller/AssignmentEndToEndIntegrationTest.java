package com.sms.backend.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sms.backend.dto.PublishAssignmentGradesRequest;
import com.sms.backend.dto.PublishAssignmentGradesResponse;
import com.sms.backend.exception.ApiException;
import com.sms.backend.model.Assignment;
import com.sms.backend.security.AcademicAccessService;
import com.sms.backend.service.AssignmentService;
import com.sms.backend.service.AssignmentSubmissionService;

@SpringBootTest
@AutoConfigureMockMvc
class AssignmentEndToEndIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AssignmentSubmissionService submissionService;

    @MockitoBean
    private AssignmentService assignmentService;

    @MockitoBean
    private AcademicAccessService accessService;

    @Test
    @DisplayName("Assigned teacher publishes graded submissions with CSRF token")
    @WithMockUser(username = "teacher@school.test", authorities = { "TEACHER" })
    void teacherPublishesGradesSuccess() throws Exception {
        Assignment assignment = new Assignment();
        assignment.setId("assign-1");
        assignment.setClassId("GRADE-10-A");
        assignment.setSubject("Mathematics");

        PublishAssignmentGradesRequest request = new PublishAssignmentGradesRequest("assign-1", null, false);
        PublishAssignmentGradesResponse response = new PublishAssignmentGradesResponse(
                "assign-1", 2, 0, 2, List.of("sub-1", "sub-2"), List.of(),
                "Successfully published grades for 2 submission(s)."
        );

        when(assignmentService.requireById("assign-1")).thenReturn(assignment);
        when(submissionService.publishAssignmentGrades(any(), eq("teacher@school.test"))).thenReturn(response);

        mockMvc.perform(post("/api/assignments/submissions/publish")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.publishedCount").value(2));
    }

    @Test
    @DisplayName("Unassigned teacher cannot publish assignment grades")
    @WithMockUser(username = "other@school.test", authorities = { "TEACHER" })
    void unassignedTeacherPublishRejected() throws Exception {
        Assignment assignment = new Assignment();
        assignment.setId("assign-1");
        assignment.setClassId("GRADE-10-A");
        assignment.setSubject("Mathematics");

        when(assignmentService.requireById("assign-1")).thenReturn(assignment);
        doThrow(ApiException.forbidden("Not assigned to this class"))
                .when(accessService).requireTeacherClass(any(), eq("GRADE-10-A"));

        PublishAssignmentGradesRequest request = new PublishAssignmentGradesRequest("assign-1", null, false);

        mockMvc.perform(post("/api/assignments/submissions/publish")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Student and Parent cannot publish assignment grades")
    @WithMockUser(username = "student@school.test", authorities = { "STUDENT" })
    void studentCannotPublishGrades() throws Exception {
        PublishAssignmentGradesRequest request = new PublishAssignmentGradesRequest("assign-1", null, false);

        mockMvc.perform(post("/api/assignments/submissions/publish")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Publish without CSRF token is rejected with 403")
    @WithMockUser(username = "teacher@school.test", authorities = { "TEACHER" })
    void publishWithoutCsrfRejected() throws Exception {
        PublishAssignmentGradesRequest request = new PublishAssignmentGradesRequest("assign-1", null, false);

        mockMvc.perform(post("/api/assignments/submissions/publish")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Unauthenticated publish request is rejected with 401")
    void unauthenticatedPublishRejected() throws Exception {
        PublishAssignmentGradesRequest request = new PublishAssignmentGradesRequest("assign-1", null, false);

        mockMvc.perform(post("/api/assignments/submissions/publish")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());
    }
}
