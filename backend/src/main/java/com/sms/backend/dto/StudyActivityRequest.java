package com.sms.backend.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

import java.time.LocalDate;

public record StudyActivityRequest(
        @NotBlank String subject,
        @NotBlank String title,
        String purpose,
        LocalDate scheduledDate,
        @Min(5) @Max(300) Integer estimatedMinutes
) {}
