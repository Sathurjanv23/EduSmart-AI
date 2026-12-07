package com.sms.backend.dto;

import java.time.LocalDateTime;
import java.util.List;

import com.sms.backend.model.Assignment;
import com.sms.backend.model.AssignmentSubmission;
import com.sms.backend.model.AssignmentSubmission.GradingHistoryEntry;

public record AssignmentSubmissionResponse(
        String id,
        String assignmentId,
        String studentId,
        String assignmentTitle,
        String subject,
        String classId,
        Integer maxMarks,
        String submissionFileUrl,
        String submissionText,
        LocalDateTime submittedAt,
        String status,
        boolean lateSubmission,
        Integer marksObtained,
        String feedback,
        LocalDateTime gradedAt,
        String gradedBy,
        boolean published,
        LocalDateTime publishedAt,
        String publishedBy,
        List<GradingHistoryEntry> gradingHistory,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {

    public static AssignmentSubmissionResponse from(
            AssignmentSubmission submission,
            Assignment assignment,
            boolean includeUnpublishedDetails) {
        boolean isPublished = Boolean.TRUE.equals(submission.getPublished())
                || "PUBLISHED".equals(submission.getStatus());
        boolean exposeGrading = includeUnpublishedDetails || isPublished;

        String effectiveStatus = submission.getStatus();
        if (!includeUnpublishedDetails && !isPublished
                && ("UNDER_REVIEW".equals(effectiveStatus) || "GRADED".equals(effectiveStatus))) {
            effectiveStatus = Boolean.TRUE.equals(submission.getLateSubmission()) ? "LATE" : "SUBMITTED";
        }

        return new AssignmentSubmissionResponse(
                submission.getId(),
                submission.getAssignmentId(),
                submission.getStudentId(),
                assignment != null ? assignment.getTitle() : null,
                assignment != null ? assignment.getSubject() : null,
                assignment != null ? assignment.getClassId() : null,
                assignment != null ? assignment.getMaxMarks() : null,
                submission.getSubmissionFileUrl(),
                submission.getSubmissionText(),
                submission.getSubmittedAt(),
                effectiveStatus,
                Boolean.TRUE.equals(submission.getLateSubmission()) || "LATE".equals(submission.getStatus()),
                exposeGrading ? submission.getMarksObtained() : null,
                exposeGrading ? submission.getFeedback() : null,
                exposeGrading ? submission.getGradedAt() : null,
                exposeGrading ? submission.getGradedBy() : null,
                isPublished,
                isPublished ? submission.getPublishedAt() : null,
                isPublished ? submission.getPublishedBy() : null,
                includeUnpublishedDetails ? submission.getGradingHistory() : List.of(),
                submission.getCreatedAt(),
                submission.getUpdatedAt());
    }
}
