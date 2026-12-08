package com.sms.backend.dto;

import jakarta.validation.constraints.NotBlank;
import java.time.LocalDate;

public record InterventionRequest(
        @NotBlank(message = "Student ID is required") String studentId,
        @NotBlank(message = "Title is required") String title,
        @NotBlank(message = "Action plan is required") String actionPlan,
        String privateNotes,
        String parentSummary,
        String status,
        LocalDate followUpDate
) {}
