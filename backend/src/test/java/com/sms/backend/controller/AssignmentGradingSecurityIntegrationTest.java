package com.sms.backend.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sms.backend.dto.AssignmentSubmissionDTO;
import com.sms.backend.dto.GradeSubmissionRequest;
import com.sms.backend.exception.ApiException;
import com.sms.backend.model.Assignment;
import com.sms.backend.model.AssignmentSubmission;
import com.sms.backend.model.Student;
import com.sms.backend.security.AcademicAccessService;
import com.sms.backend.service.AssignmentService;
import com.sms.backend.service.AssignmentSubmissionService;
import com.sms.backend.service.FileStorageService;

@SpringBootTest
@AutoConfigureMockMvc
class AssignmentGradingSecurityIntegrationTest {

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

    @MockitoBean
    private FileStorageService fileStorageService;

    @Test
    @DisplayName("Assigned teacher can grade a submission")
    @WithMockUser(username = "teacher@school.edu", authorities = { "TEACHER" })
    void assignedTeacherCanGradeSubmission() throws Exception {
        Assignment assignment = sampleAssignment();
        AssignmentSubmission graded = sampleSubmission("GRADED", 92, "Well structured", false);

        when(submissionService.requireById("sub-1")).thenReturn(graded);
        when(assignmentService.requireById("assign-1")).thenReturn(assignment);
        when(submissionService.gradeSubmission("sub-1", 92, "Well structured", "teacher@school.edu"))
                .thenReturn(graded);

        mockMvc.perform(patch("/api/assignments/submissions/sub-1/grade")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new GradeSubmissionRequest(92, "Well structured"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("GRADED"))
                .andExpect(jsonPath("$.marksObtained").value(92));
    }

    @Test
    @DisplayName("Unassigned teacher is rejected from grading")
    @WithMockUser(username = "other-teacher@school.edu", authorities = { "TEACHER" })
    void unassignedTeacherRejectedFromGrading() throws Exception {
        Assignment assignment = sampleAssignment();
        AssignmentSubmission submission = sampleSubmission("SUBMITTED", null, null, false);

        when(submissionService.requireById("sub-1")).thenReturn(submission);
        when(assignmentService.requireById("assign-1")).thenReturn(assignment);
        doThrow(ApiException.forbidden("Not assigned to this class"))
                .when(accessService).requireTeacherClass(any(), eq("GRADE-10-A"));

        mockMvc.perform(patch("/api/assignments/submissions/sub-1/grade")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new GradeSubmissionRequest(80, "Nice"))))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Teacher without subject assignment is rejected from grading")
    @WithMockUser(username = "teacher@school.edu", authorities = { "TEACHER" })
    void unauthorizedSubjectRejectedFromGrading() throws Exception {
        Assignment assignment = sampleAssignment();
        AssignmentSubmission submission = sampleSubmission("SUBMITTED", null, null, false);

        when(submissionService.requireById("sub-1")).thenReturn(submission);
        when(assignmentService.requireById("assign-1")).thenReturn(assignment);
        doThrow(ApiException.forbidden("Not assigned to this subject"))
                .when(accessService).requireTeacherSubject(any(), eq("Mathematics"));

        mockMvc.perform(patch("/api/assignments/submissions/sub-1/grade")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new GradeSubmissionRequest(80, "Nice"))))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Student cannot grade a submission")
    @WithMockUser(username = "student@school.edu", authorities = { "STUDENT" })
    void studentCannotGradeSubmission() throws Exception {
        Assignment assignment = sampleAssignment();
        AssignmentSubmission submission = sampleSubmission("SUBMITTED", null, null, false);

        when(submissionService.requireById("sub-1")).thenReturn(submission);
        when(assignmentService.requireById("assign-1")).thenReturn(assignment);
        doThrow(ApiException.forbidden("Teacher or Admin role required"))
                .when(accessService).requireTeacherClass(any(), eq("GRADE-10-A"));

        mockMvc.perform(patch("/api/assignments/submissions/sub-1/grade")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new GradeSubmissionRequest(100, "Self grade"))))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Parent cannot grade a submission")
    @WithMockUser(username = "parent@school.edu", authorities = { "PARENT" })
    void parentCannotGradeSubmission() throws Exception {
        Assignment assignment = sampleAssignment();
        AssignmentSubmission submission = sampleSubmission("SUBMITTED", null, null, false);

        when(submissionService.requireById("sub-1")).thenReturn(submission);
        when(assignmentService.requireById("assign-1")).thenReturn(assignment);
        doThrow(ApiException.forbidden("Teacher or Admin role required"))
                .when(accessService).requireTeacherClass(any(), eq("GRADE-10-A"));

        mockMvc.perform(patch("/api/assignments/submissions/sub-1/grade")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new GradeSubmissionRequest(100, "Parent grade"))))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Invalid negative score is rejected with 400 Bad Request")
    @WithMockUser(username = "teacher@school.edu", authorities = { "TEACHER" })
    void negativeScoreRejected() throws Exception {
        mockMvc.perform(patch("/api/assignments/submissions/sub-1/grade")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new GradeSubmissionRequest(-5, "Invalid"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Missing submission returns 404 Not Found")
    @WithMockUser(username = "teacher@school.edu", authorities = { "TEACHER" })
    void missingSubmissionReturnsNotFound() throws Exception {
        when(submissionService.requireById("missing-id"))
                .thenThrow(ApiException.notFound("Assignment submission"));

        mockMvc.perform(patch("/api/assignments/submissions/missing-id/grade")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new GradeSubmissionRequest(75, "Ok"))))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Published grade cannot be overwritten")
    @WithMockUser(username = "teacher@school.edu", authorities = { "TEACHER" })
    void publishedGradeImmutabilityEnforced() throws Exception {
        Assignment assignment = sampleAssignment();
        AssignmentSubmission published = sampleSubmission("PUBLISHED", 90, "Final", true);

        when(submissionService.requireById("sub-1")).thenReturn(published);
        when(assignmentService.requireById("assign-1")).thenReturn(assignment);
        when(submissionService.gradeSubmission("sub-1", 95, "Changed", "teacher@school.edu"))
                .thenThrow(ApiException.conflict("GRADE_ALREADY_PUBLISHED", "Published grades cannot be overwritten"));

        mockMvc.perform(patch("/api/assignments/submissions/sub-1/grade")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new GradeSubmissionRequest(95, "Changed"))))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("Teacher can transition submission to UNDER_REVIEW")
    @WithMockUser(username = "teacher@school.edu", authorities = { "TEACHER" })
    void teacherCanMarkSubmissionUnderReview() throws Exception {
        Assignment assignment = sampleAssignment();
        AssignmentSubmission reviewed = sampleSubmission("UNDER_REVIEW", 85, "Draft comment", false);

        when(submissionService.requireById("sub-1")).thenReturn(reviewed);
        when(assignmentService.requireById("assign-1")).thenReturn(assignment);
        when(submissionService.markUnderReview("sub-1")).thenReturn(reviewed);

        mockMvc.perform(patch("/api/assignments/submissions/sub-1/review")
                .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UNDER_REVIEW"))
                .andExpect(jsonPath("$.marksObtained").value(85));
    }

    @Test
    @DisplayName("Student cannot see unpublished marks or feedback on submission detail")
    @WithMockUser(username = "student@school.edu", authorities = { "STUDENT" })
    void studentCannotSeeUnpublishedGradeOrFeedback() throws Exception {
        Assignment assignment = sampleAssignment();
        AssignmentSubmission gradedUnpublished = sampleSubmission("GRADED", 88, "Internal teacher note", false);

        when(submissionService.requireById("sub-1")).thenReturn(gradedUnpublished);
        when(assignmentService.requireById("assign-1")).thenReturn(assignment);
        when(accessService.hasAuthority(any(), eq("STUDENT"))).thenReturn(true);
        when(accessService.requireStudentAccess(any(), eq("student-1"))).thenReturn(sampleStudent());

        mockMvc.perform(get("/api/assignments/submissions/sub-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("GRADED"))
                .andExpect(jsonPath("$.marksObtained").doesNotExist())
                .andExpect(jsonPath("$.feedback").doesNotExist())
                .andExpect(jsonPath("$.published").value(false));
    }

    @Test
    @DisplayName("Missing CSRF token is rejected on grade mutation")
    @WithMockUser(username = "teacher@school.edu", authorities = { "TEACHER" })
    void csrfEnforcedOnGradeMutation() throws Exception {
        mockMvc.perform(patch("/api/assignments/submissions/sub-1/grade")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new GradeSubmissionRequest(90, "Ok"))))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Unauthenticated request is rejected")
    void unauthenticatedRequestRejected() throws Exception {
        mockMvc.perform(get("/api/assignments/submissions/sub-1"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Unauthorized attachment download is rejected with 403")
    @WithMockUser(username = "other-student@school.edu", authorities = { "STUDENT" })
    void unauthorizedAttachmentDownloadRejected() throws Exception {
        doThrow(ApiException.forbidden("Access denied"))
                .when(accessService).requireFileAccess(any(), eq("secret-submission.pdf"));

        mockMvc.perform(get("/api/uploads/secret-submission.pdf"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Authorized attachment download succeeds")
    @WithMockUser(username = "teacher@school.edu", authorities = { "TEACHER" })
    void authorizedAttachmentDownloadSucceeds() throws Exception {
        when(fileStorageService.loadAsResource("submission.pdf"))
                .thenReturn(new ByteArrayResource("pdf-bytes".getBytes()));
        when(fileStorageService.getContentType("submission.pdf"))
                .thenReturn("application/pdf");

        mockMvc.perform(get("/api/uploads/submission.pdf"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Existing student submission workflow regression")
    @WithMockUser(username = "student@school.edu", authorities = { "STUDENT" })
    void existingStudentSubmissionWorkflowWorks() throws Exception {
        Student student = sampleStudent();
        AssignmentSubmission created = sampleSubmission("SUBMITTED", null, null, false);
        AssignmentSubmissionDTO dto = new AssignmentSubmissionDTO();
        dto.setAssignmentId("assign-1");
        dto.setSubmissionText("My completed assignment");

        when(accessService.currentStudent(any())).thenReturn(student);
        when(submissionService.submitAssignment(any(), eq(student))).thenReturn(created);

        mockMvc.perform(post("/api/assignments/submissions")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value("sub-1"))
                .andExpect(jsonPath("$.status").value("SUBMITTED"));
    }

    private Assignment sampleAssignment() {
        Assignment assignment = new Assignment();
        assignment.setId("assign-1");
        assignment.setTitle("Algebra Homework");
        assignment.setClassId("GRADE-10-A");
        assignment.setSubject("Mathematics");
        assignment.setMaxMarks(100);
        assignment.setStatus("ACTIVE");
        assignment.setDueDate(LocalDateTime.now().plusDays(2));
        return assignment;
    }

    private AssignmentSubmission sampleSubmission(String status, Integer marks, String feedback, boolean published) {
        AssignmentSubmission submission = new AssignmentSubmission();
        submission.setId("sub-1");
        submission.setAssignmentId("assign-1");
        submission.setStudentId("student-1");
        submission.setStatus(status);
        submission.setMarksObtained(marks);
        submission.setFeedback(feedback);
        submission.setPublished(published);
        submission.setSubmittedAt(LocalDateTime.now());
        return submission;
    }

    private Student sampleStudent() {
        Student student = new Student();
        student.setId("student-1");
        student.setEmail("student@school.edu");
        student.setStudentClass("GRADE-10-A");
        return student;
    }
}
