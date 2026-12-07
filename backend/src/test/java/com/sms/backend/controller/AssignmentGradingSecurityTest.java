package com.sms.backend.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.sms.backend.exception.ApiException;
import com.sms.backend.model.Assignment;
import com.sms.backend.model.AssignmentSubmission;
import com.sms.backend.model.Student;
import com.sms.backend.security.AcademicAccessService;
import com.sms.backend.service.AssignmentService;
import com.sms.backend.service.AssignmentSubmissionService;

@SpringBootTest
@AutoConfigureMockMvc
class AssignmentGradingSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AssignmentSubmissionService submissionService;

    @MockitoBean
    private AssignmentService assignmentService;

    @MockitoBean
    private AcademicAccessService accessService;

    @Test
    @WithMockUser(username = "teacher1", authorities = {"TEACHER"})
    void assignedTeacherCanGradeSubmission() throws Exception {
        Assignment assignment = assignment();
        AssignmentSubmission submission = submission("SUBMITTED", false);
        AssignmentSubmission graded = submission("GRADED", false);
        graded.setMarksObtained(85);
        graded.setFeedback("Good work");
        graded.setGradedBy("teacher1");

        when(submissionService.requireById("sub-1")).thenReturn(submission);
        when(assignmentService.requireById("assign-1")).thenReturn(assignment);
        doNothing().when(accessService).requireTeacherClass(any(), eq("GRADE-10-A"));
        doNothing().when(accessService).requireTeacherSubject(any(), eq("Mathematics"));
        when(submissionService.gradeSubmission("sub-1", 85, "Good work", "teacher1")).thenReturn(graded);

        mockMvc.perform(patch("/api/assignments/submissions/sub-1/grade")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"marks\":85,\"feedback\":\"Good work\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("GRADED"))
                .andExpect(jsonPath("$.marksObtained").value(85));
    }

    @Test
    @WithMockUser(username = "teacher2", authorities = {"TEACHER"})
    void unassignedTeacherIsRejected() throws Exception {
        Assignment assignment = assignment();
        AssignmentSubmission submission = submission("SUBMITTED", false);

        when(submissionService.requireById("sub-1")).thenReturn(submission);
        when(assignmentService.requireById("assign-1")).thenReturn(assignment);
        doThrow(ApiException.forbidden("Teacher is not assigned to this class"))
                .when(accessService).requireTeacherClass(any(), eq("GRADE-10-A"));

        mockMvc.perform(patch("/api/assignments/submissions/sub-1/grade")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"marks\":85,\"feedback\":\"Good work\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "teacher3", authorities = {"TEACHER"})
    void unauthorizedSubjectIsRejected() throws Exception {
        Assignment assignment = assignment();
        AssignmentSubmission submission = submission("SUBMITTED", false);

        when(submissionService.requireById("sub-1")).thenReturn(submission);
        when(assignmentService.requireById("assign-1")).thenReturn(assignment);
        doNothing().when(accessService).requireTeacherClass(any(), eq("GRADE-10-A"));
        doThrow(ApiException.forbidden("Teacher is not assigned to this subject"))
                .when(accessService).requireTeacherSubject(any(), eq("Mathematics"));

        mockMvc.perform(patch("/api/assignments/submissions/sub-1/grade")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"marks\":85,\"feedback\":\"Good work\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "student1", authorities = {"STUDENT"})
    void studentCannotGradeSubmission() throws Exception {
        Assignment assignment = assignment();
        AssignmentSubmission submission = submission("SUBMITTED", false);

        when(submissionService.requireById("sub-1")).thenReturn(submission);
        when(assignmentService.requireById("assign-1")).thenReturn(assignment);
        doThrow(ApiException.forbidden("Access denied"))
                .when(accessService).requireTeacherClass(any(), eq("GRADE-10-A"));

        mockMvc.perform(patch("/api/assignments/submissions/sub-1/grade")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"marks\":100,\"feedback\":\"Self grade\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "parent1", authorities = {"PARENT"})
    void parentCannotGradeSubmission() throws Exception {
        Assignment assignment = assignment();
        AssignmentSubmission submission = submission("SUBMITTED", false);

        when(submissionService.requireById("sub-1")).thenReturn(submission);
        when(assignmentService.requireById("assign-1")).thenReturn(assignment);
        doThrow(ApiException.forbidden("Access denied"))
                .when(accessService).requireTeacherClass(any(), eq("GRADE-10-A"));

        mockMvc.perform(patch("/api/assignments/submissions/sub-1/grade")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"marks\":100,\"feedback\":\"Parent grade\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "teacher1", authorities = {"TEACHER"})
    void csrfIsEnforcedOnGradeMutation() throws Exception {
        mockMvc.perform(patch("/api/assignments/submissions/sub-1/grade")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"marks\":85,\"feedback\":\"Good work\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void unauthenticatedRequestIsRejected() throws Exception {
        mockMvc.perform(get("/api/assignments/submissions/sub-1"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "student1", authorities = {"STUDENT"})
    void studentCannotSeeUnpublishedGradeOrFeedback() throws Exception {
        Assignment assignment = assignment();
        AssignmentSubmission submission = submission("GRADED", false);
        submission.setMarksObtained(85);
        submission.setFeedback("Internal draft feedback");

        when(submissionService.requireById("sub-1")).thenReturn(submission);
        when(assignmentService.requireById("assign-1")).thenReturn(assignment);
        when(accessService.hasAuthority(any(), eq("ADMIN"))).thenReturn(false);
        when(accessService.hasAuthority(any(), eq("TEACHER"))).thenReturn(false);
        when(accessService.requireStudentAccess(any(), eq("student-1"))).thenReturn(new Student());

        mockMvc.perform(get("/api/assignments/submissions/sub-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("GRADED"))
                .andExpect(jsonPath("$.marksObtained").doesNotExist())
                .andExpect(jsonPath("$.feedback").doesNotExist());
    }

    @Test
    @WithMockUser(username = "student2", authorities = {"STUDENT"})
    void studentCannotAccessOtherStudentsSubmission() throws Exception {
        Assignment assignment = assignment();
        AssignmentSubmission submission = submission("SUBMITTED", false);

        when(submissionService.requireById("sub-1")).thenReturn(submission);
        when(assignmentService.requireById("assign-1")).thenReturn(assignment);
        when(accessService.hasAuthority(any(), eq("ADMIN"))).thenReturn(false);
        when(accessService.hasAuthority(any(), eq("TEACHER"))).thenReturn(false);
        doThrow(ApiException.forbidden("Access denied"))
                .when(accessService).requireStudentAccess(any(), eq("student-1"));

        mockMvc.perform(get("/api/assignments/submissions/sub-1"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "teacher1", authorities = {"TEACHER"})
    void teacherCanMarkSubmissionUnderReview() throws Exception {
        Assignment assignment = assignment();
        AssignmentSubmission submission = submission("SUBMITTED", false);
        AssignmentSubmission reviewed = submission("UNDER_REVIEW", false);

        when(submissionService.requireById("sub-1")).thenReturn(submission);
        when(assignmentService.requireById("assign-1")).thenReturn(assignment);
        doNothing().when(accessService).requireTeacherClass(any(), eq("GRADE-10-A"));
        doNothing().when(accessService).requireTeacherSubject(any(), eq("Mathematics"));
        when(submissionService.markUnderReview("sub-1")).thenReturn(reviewed);

        mockMvc.perform(patch("/api/assignments/submissions/sub-1/review").with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UNDER_REVIEW"));
    }

    @Test
    @WithMockUser(username = "parent1", authorities = {"PARENT"})
    void unauthorizedAttachmentDownloadIsRejected() throws Exception {
        doThrow(ApiException.forbidden("Access denied"))
                .when(accessService).requireFileAccess(any(), eq("secret-submission.pdf"));

        mockMvc.perform(get("/api/uploads/secret-submission.pdf"))
                .andExpect(status().isForbidden());
    }

    private Assignment assignment() {
        Assignment assignment = new Assignment();
        assignment.setId("assign-1");
        assignment.setTitle("Algebra Homework 1");
        assignment.setClassId("GRADE-10-A");
        assignment.setSubject("Mathematics");
        assignment.setMaxMarks(100);
        assignment.setDueDate(LocalDateTime.now().plusDays(2));
        return assignment;
    }

    private AssignmentSubmission submission(String status, boolean published) {
        AssignmentSubmission submission = new AssignmentSubmission();
        submission.setId("sub-1");
        submission.setAssignmentId("assign-1");
        submission.setStudentId("student-1");
        submission.setStatus(status);
        submission.setPublished(published);
        submission.setSubmittedAt(LocalDateTime.now().minusHours(2));
        return submission;
    }
}
