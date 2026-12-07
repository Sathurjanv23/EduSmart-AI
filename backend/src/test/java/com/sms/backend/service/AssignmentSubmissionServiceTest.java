package com.sms.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.sms.backend.dto.AssignmentSubmissionDTO;
import com.sms.backend.exception.ApiException;
import com.sms.backend.model.Assignment;
import com.sms.backend.model.AssignmentSubmission;
import com.sms.backend.model.Student;
import com.sms.backend.repository.AssignmentSubmissionRepository;

@ExtendWith(MockitoExtension.class)
class AssignmentSubmissionServiceTest {
    @Mock AssignmentSubmissionRepository repository;
    @Mock AssignmentService assignmentService;

    private AssignmentSubmissionService service;

    @BeforeEach
    void setUp() {
        service = new AssignmentSubmissionService(repository, assignmentService);
    }

    @Test
    void submissionUsesAuthenticatedStudentAndUpdatesExistingDraft() {
        Assignment assignment = assignment();
        Student student = student();
        AssignmentSubmission existing = new AssignmentSubmission();
        existing.setId("submission-1");
        existing.setAssignmentId("assignment-1");
        existing.setStudentId("student-1");
        existing.setStatus("SUBMITTED");
        AssignmentSubmissionDTO request = new AssignmentSubmissionDTO();
        request.setAssignmentId("assignment-1");
        request.setStudentId("someone-else");
        request.setSubmissionText("My own work");

        when(assignmentService.requireById("assignment-1")).thenReturn(assignment);
        when(repository.findByAssignmentIdAndStudentId("assignment-1", "student-1"))
                .thenReturn(Optional.of(existing));
        when(repository.save(existing)).thenReturn(existing);

        AssignmentSubmission result = service.submitAssignment(request, student);

        assertEquals("student-1", result.getStudentId());
        assertEquals("My own work", result.getSubmissionText());
    }

    @Test
    void gradeCannotExceedAssignmentMaximum() {
        Assignment assignment = assignment();
        AssignmentSubmission submission = new AssignmentSubmission();
        submission.setAssignmentId("assignment-1");
        when(repository.findById("submission-1")).thenReturn(Optional.of(submission));
        when(assignmentService.requireById("assignment-1")).thenReturn(assignment);

        assertThrows(ApiException.class, () -> service.gradeSubmission("submission-1", 101, null, "teacher"));
    }

    @Test
    void publishedGradeCannotBeOverwrittenWithCode() {
        Assignment assignment = assignment();
        AssignmentSubmission submission = new AssignmentSubmission();
        submission.setId("submission-1");
        submission.setAssignmentId("assignment-1");
        submission.setStatus("PUBLISHED");
        submission.setPublished(true);
        when(repository.findById("submission-1")).thenReturn(Optional.of(submission));

        assertThrows(ApiException.class, () -> service.gradeSubmission("submission-1", 80, "New", "teacher"));
    }

    @Test
    void duplicateIdenticalGradeIsIdempotent() {
        Assignment assignment = assignment();
        AssignmentSubmission submission = new AssignmentSubmission();
        submission.setId("submission-1");
        submission.setAssignmentId("assignment-1");
        submission.setStatus("GRADED");
        submission.setMarksObtained(85);
        submission.setFeedback("Good work");
        when(repository.findById("submission-1")).thenReturn(Optional.of(submission));
        when(assignmentService.requireById("assignment-1")).thenReturn(assignment);
        when(repository.save(submission)).thenReturn(submission);

        AssignmentSubmission result = service.gradeSubmission("submission-1", 85, "Good work", "teacher");
        assertEquals(85, result.getMarksObtained());
        assertEquals(0, result.getGradingHistory().size());
    }

    @Test
    void publishedGradeCannotBeOverwrittenOrMovedBackToReview() {
        AssignmentSubmission submission = new AssignmentSubmission();
        submission.setId("submission-1");
        submission.setAssignmentId("assignment-1");
        submission.setStatus("PUBLISHED");
        submission.setPublished(true);

        when(repository.findById("submission-1")).thenReturn(Optional.of(submission));

        assertThrows(ApiException.class, () -> service.gradeSubmission("submission-1", 90, "Late edit", "teacher@school.edu"));
        assertThrows(ApiException.class, () -> service.markUnderReview("submission-1"));
    }

    @Test
    void duplicateIdenticalGradeRequestIsIdempotent() {
        Assignment assignment = assignment();
        AssignmentSubmission submission = new AssignmentSubmission();
        submission.setId("submission-1");
        submission.setAssignmentId("assignment-1");
        submission.setStatus("GRADED");
        submission.setMarksObtained(88);
        submission.setFeedback("Good work");

        when(repository.findById("submission-1")).thenReturn(Optional.of(submission));
        when(assignmentService.requireById("assignment-1")).thenReturn(assignment);
        when(repository.save(submission)).thenReturn(submission);

        AssignmentSubmission result = service.gradeSubmission("submission-1", 88, "Good work", "teacher@school.edu");

        assertEquals("GRADED", result.getStatus());
        assertEquals(88, result.getMarksObtained());
        assertEquals(0, result.getGradingHistory().size());
    }

    @Test
    void gradeCannotBeNegative() {
        Assignment assignment = assignment();
        AssignmentSubmission submission = new AssignmentSubmission();
        submission.setAssignmentId("assignment-1");
        when(repository.findById("submission-1")).thenReturn(Optional.of(submission));
        when(assignmentService.requireById("assignment-1")).thenReturn(assignment);

        assertThrows(ApiException.class, () -> service.gradeSubmission("submission-1", -1, null, "teacher"));
    }

    @Test
    void gradeSucceedsForValidScoreAndTrimsFeedback() {
        Assignment assignment = assignment();
        AssignmentSubmission submission = new AssignmentSubmission();
        submission.setId("submission-1");
        submission.setAssignmentId("assignment-1");
        submission.setStatus("SUBMITTED");
        when(repository.findById("submission-1")).thenReturn(Optional.of(submission));
        when(assignmentService.requireById("assignment-1")).thenReturn(assignment);
        when(repository.save(any(AssignmentSubmission.class))).thenAnswer(inv -> inv.getArgument(0));

        AssignmentSubmission graded = service.gradeSubmission("submission-1", 88, "  Well done!  ", "teacher-1");

        assertEquals("GRADED", graded.getStatus());
        assertEquals(88, graded.getMarksObtained());
        assertEquals("Well done!", graded.getFeedback());
        assertEquals("teacher-1", graded.getGradedBy());
        assertNotNull(graded.getGradedAt());
    }

    @Test
    void markUnderReviewTransitionsSubmittedAndRejectsGraded() {
        AssignmentSubmission submitted = new AssignmentSubmission();
        submitted.setId("submission-1");
        submitted.setStatus("SUBMITTED");
        when(repository.findById("submission-1")).thenReturn(Optional.of(submitted));
        when(repository.save(any(AssignmentSubmission.class))).thenAnswer(inv -> inv.getArgument(0));

        AssignmentSubmission reviewed = service.markUnderReview("submission-1");
        assertEquals("UNDER_REVIEW", reviewed.getStatus());

        AssignmentSubmission graded = new AssignmentSubmission();
        graded.setId("submission-2");
        graded.setStatus("GRADED");
        when(repository.findById("submission-2")).thenReturn(Optional.of(graded));

        ApiException ex = assertThrows(ApiException.class, () -> service.markUnderReview("submission-2"));
        assertEquals("INVALID_STATUS_TRANSITION", ex.getCode());
    }

    private Assignment assignment() {
        Assignment assignment = new Assignment();
        assignment.setId("assignment-1");
        assignment.setClassId("GRADE-10-A");
        assignment.setStatus("ACTIVE");
        assignment.setMaxMarks(100);
        assignment.setDueDate(LocalDateTime.now().plusDays(1));
        return assignment;
    }

    private Student student() {
        Student student = new Student();
        student.setId("student-1");
        student.setStudentClass("GRADE-10-A");
        return student;
    }
}
