package com.sms.backend.dto;

import java.time.Instant;
import java.util.List;

public record StudyAssistantResponse(
        String studentId,
        String guidance,
        List<String> suggestedSteps,
        String mode,
        Instant generatedAt
) {}
