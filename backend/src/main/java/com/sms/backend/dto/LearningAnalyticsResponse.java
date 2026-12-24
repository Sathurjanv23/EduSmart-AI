package com.sms.backend.dto;

import java.time.Instant;

public record LearningAnalyticsResponse(
        String schoolId,
        long totalPlans,
        long totalGoals,
        long completedGoals,
        long totalActivities,
        long completedActivities,
        Instant evaluatedAt
) {}
