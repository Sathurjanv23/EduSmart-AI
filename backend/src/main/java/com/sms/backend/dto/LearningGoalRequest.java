package com.sms.backend.dto;

import jakarta.validation.constraints.NotBlank;
import java.time.LocalDate;

public record LearningGoalRequest(
        @NotBlank(message = "Subject is required") String subject,
        @NotBlank(message = "Title is required") String title,
        String targetDescription,
        LocalDate targetDate,
        String priority,
        String status
) {}
