package com.sms.backend.dto;

import com.sms.backend.model.AcademicRiskLevel;
import java.time.Instant;
import java.util.Map;

public record SchoolAnalyticsResponse(
        String schoolId,
        int totalStudentsEvaluated,
        Double averageMarksPercentage,
        Double averageAttendanceRatePercentage,
        Map<AcademicRiskLevel, Long> riskDistribution,
        int openInterventionsCount,
        Instant evaluatedAt
) {}
