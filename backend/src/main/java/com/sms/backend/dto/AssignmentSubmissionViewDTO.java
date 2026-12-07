package com.sms.backend.dto;

import java.time.LocalDateTime;

import com.sms.backend.model.Assignment;
import com.sms.backend.model.AssignmentSubmission;

/**
 * Typed response DTO for assignment submission listing, detail, and grading context.
 * Unpublished grades and teacher feedback are masked unless {@code includeUnpublishedGrading} is true.
 */
public record AssignmentSubmissionViewDTO(
        String id,
        String assignmentId,
        String assignmentTitle,
        String classId,
        String subject,
        Integer maxMarks,
        LocalDateTime dueDate,
        String studentId,
        String submissionFileUrl,
        String submissionText,
        LocalDateTime submittedAt,
        String status,
        boolean late,
        Integer marksObtained,
        String feedback,
        LocalDateTime gradedAt,
        String gradedBy,
        boolean published,
        LocalDateTime publishedAt,
        String publishedBy,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {

    public static AssignmentSubmissionViewDTO from(
            AssignmentSubmission submission,
            Assignment assignment,
            boolean includeUnpublishedGrading) {
        boolean showGrading = includeUnpublishedGrading || submission.isPublished()
                || "PUBLISHED".equals(submission.getStatus());
        boolean isLate = "LATE".equals(submission.getStatus())
                || (assignment != null && assignment.getDueDate() != null
                        && submission.getSubmittedAt() != null
                        && submission.getSubmittedAt().isAfter(assignment.getDueDate()));
        return new AssignmentSubmissionViewDTO(
                submission.getId(),
                submission.getAssignmentId(),
                assignment != null ? assignment.getTitle() : null,
                assignment != null ? assignment.getClassId() : null,
                assignment != null ? assignment.getSubject() : null,
                assignment != null ? assignment.getMaxMarks() : null,
                assignment != null ? assignment.getDueDate() : null,
                submission.getStudentId(),
                submission.getSubmissionFileUrl(),
                submission.getSubmissionText(),
                submission.getSubmittedAt(),
                submission.getStatus(),
                isLate,
                showGrading ? submission.getMarksObtained() : null,
                showGrading ? submission.getFeedback() : null,
                showGrading ? submission.getGradedAt() : null,
                showGrading ? submission.getGradedBy() : null,
                submission.isPublished(),
                submission.getPublishedAt(),
                submission.getPublishedBy(),
                submission.getCreatedAt(),
                submission.getUpdatedAt());
    }
}
