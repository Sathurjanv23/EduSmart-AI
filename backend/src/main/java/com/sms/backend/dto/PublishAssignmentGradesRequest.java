package com.sms.backend.dto;

import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request payload to publish graded assignment submissions for a teacher-authorized assignment.
 */
public record PublishAssignmentGradesRequest(
        @NotBlank(message = "assignmentId is required")
        @Size(max = 100)
        String assignmentId,

        List<String> submissionIds,

        boolean allowPartial
) {
}
