package com.sms.backend.dto;

import com.sms.backend.model.AcademicRiskLevel;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record AcademicInsightResponse(
        String studentId,
        String studentName,
        String schoolId,
        String classId,
        Double averageMarksPercentage,
        Double attendanceRatePercentage,
        int publishedMarksCount,
        int attendanceRecordsCount,
        Map<String, Double> subjectAverages,
        AcademicRiskLevel riskLevel,
        List<String> observedIndicators,
        List<String> recommendations,
        String dataCompleteness,
        String explanation,
        Instant evaluatedAt
) {}
