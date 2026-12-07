package com.sms.backend.dto;

import java.util.List;

/**
 * Summary response returned after publishing graded assignment submissions.
 */
public record PublishAssignmentGradesResponse(
        String assignmentId,
        int publishedCount,
        int alreadyPublishedCount,
        int totalTargeted,
        List<String> publishedIds,
        List<String> alreadyPublishedIds,
        String message
) {
}
