package com.sms.backend.dto;

import jakarta.validation.constraints.NotBlank;

public record StudyAssistantRequest(
        @NotBlank(message = "Question or topic is required") String prompt
) {}
