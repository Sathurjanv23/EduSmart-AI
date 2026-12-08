package com.sms.backend.service;

import com.sms.backend.dto.AcademicInsightResponse;
import com.sms.backend.dto.SchoolAnalyticsResponse;
import com.sms.backend.model.AcademicRiskLevel;
import com.sms.backend.model.Attendance;
import com.sms.backend.model.Marks;
import com.sms.backend.model.Student;
import com.sms.backend.security.TenantContext;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Explainable, tenant-safe academic performance intelligence & early warning service.
 * Aggregates published marks and attendance records without fabricating missing scores.
 */
@Service
public class PerformanceIntelligenceService {

    private final StudentService studentService;
    private final MarksService marksService;
    private final AttendanceService attendanceService;
    private final StudentInterventionService interventionService;

    public PerformanceIntelligenceService(
            StudentService studentService,
            MarksService marksService,
            AttendanceService attendanceService,
            StudentInterventionService interventionService) {
        this.studentService = studentService;
        this.marksService = marksService;
        this.attendanceService = attendanceService;
        this.interventionService = interventionService;
    }

    public AcademicInsightResponse evaluateStudent(String studentId) {
        Student student = studentService.requireEntity(studentId);
        List<Marks> publishedMarks = marksService.getPublishedMarksByStudent(student.getId());
        List<Attendance> attendanceRecords = attendanceService.getAttendanceByStudentId(student.getId());

        Map<String, List<Double>> subjectPercentages = new LinkedHashMap<>();
        double totalPercentage = 0.0;
        int validMarksCount = 0;

        for (Marks m : publishedMarks) {
            if (m.getTotalMarks() > 0) {
                double pct = (m.getMarks() * 100.0) / m.getTotalMarks();
                totalPercentage += pct;
                validMarksCount++;
                String subject = m.getSubject() != null ? m.getSubject() : "General";
                subjectPercentages.computeIfAbsent(subject, k -> new ArrayList<>()).add(pct);
            }
        }

        Double averageMarksPercentage = validMarksCount > 0
                ? Math.round((totalPercentage / validMarksCount) * 10.0) / 10.0
                : null;

        Map<String, Double> subjectAverages = new LinkedHashMap<>();
        for (Map.Entry<String, List<Double>> entry : subjectPercentages.entrySet()) {
            double avg = entry.getValue().stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
            subjectAverages.put(entry.getKey(), Math.round(avg * 10.0) / 10.0);
        }

        long presentOrLate = attendanceRecords.stream()
                .filter(a -> "PRESENT".equalsIgnoreCase(a.getStatus()) || "LATE".equalsIgnoreCase(a.getStatus()))
                .count();
        Double attendanceRatePercentage = !attendanceRecords.isEmpty()
                ? Math.round(((presentOrLate * 100.0) / attendanceRecords.size()) * 10.0) / 10.0
                : null;

        List<String> indicators = new ArrayList<>();
        List<String> recommendations = new ArrayList<>();
        AcademicRiskLevel riskLevel;
        String dataCompleteness;
        String explanation;

        if (validMarksCount == 0 && attendanceRecords.isEmpty()) {
            riskLevel = AcademicRiskLevel.INSUFFICIENT_DATA;
            dataCompleteness = "NO_RECORDS";
            explanation = "Insufficient published marks and attendance records to evaluate academic risk.";
            recommendations.add("Record published assessments and attendance to enable academic insights.");
        } else {
            dataCompleteness = (validMarksCount > 0 && !attendanceRecords.isEmpty()) ? "COMPLETE" : "PARTIAL";

            if (averageMarksPercentage != null && averageMarksPercentage < 50.0) {
                indicators.add("Low published assessment average (" + averageMarksPercentage + "%)");
                recommendations.add("Schedule targeted revision and teacher support for low-scoring subjects.");
            } else if (averageMarksPercentage != null && averageMarksPercentage < 65.0) {
                indicators.add("Moderate published assessment average (" + averageMarksPercentage + "%)");
                recommendations.add("Review recent assessment feedback to strengthen core concepts.");
            }

            if (attendanceRatePercentage != null && attendanceRatePercentage < 75.0) {
                indicators.add("Low attendance rate (" + attendanceRatePercentage + "%)");
                recommendations.add("Address attendance consistency with student and linked parent/guardian.");
            }

            for (Map.Entry<String, Double> entry : subjectAverages.entrySet()) {
                if (entry.getValue() < 50.0) {
                    indicators.add("Subject difficulty in " + entry.getKey() + " (" + entry.getValue() + "%)");
                    recommendations.add("Focus additional practice on " + entry.getKey() + ".");
                }
            }

            if ((averageMarksPercentage != null && averageMarksPercentage < 50.0)
                    || (attendanceRatePercentage != null && attendanceRatePercentage < 75.0)
                    || indicators.size() >= 2) {
                riskLevel = AcademicRiskLevel.ELEVATED_CONCERN;
                explanation = "Multiple or severe academic/attendance indicators observed; teacher review recommended.";
            } else if (!indicators.isEmpty()) {
                riskLevel = AcademicRiskLevel.MONITOR;
                explanation = "Moderate academic or attendance indicators observed; continue monitoring.";
            } else {
                riskLevel = AcademicRiskLevel.NO_WARNING;
                explanation = "Published assessment and attendance indicators are within expected ranges.";
                recommendations.add("Maintain current study consistency and assessment completion.");
            }
        }

        String schoolId = student.getSchoolId() != null ? student.getSchoolId() : TenantContext.getSchoolId();

        return new AcademicInsightResponse(
                student.getId(),
                student.getName(),
                schoolId,
                student.getStudentClass(),
                averageMarksPercentage,
                attendanceRatePercentage,
                validMarksCount,
                attendanceRecords.size(),
                subjectAverages,
                riskLevel,
                indicators,
                recommendations,
                dataCompleteness,
                explanation,
                Instant.now()
        );
    }

    public List<AcademicInsightResponse> getClassInsights(String classId) {
        return studentService.getStudentsByClass(classId).stream()
                .map(s -> evaluateStudent(s.id()))
                .toList();
    }

    public SchoolAnalyticsResponse getSchoolAnalytics() {
        List<AcademicInsightResponse> all = studentService.getAllStudents().stream()
                .map(s -> evaluateStudent(s.id()))
                .toList();

        Map<AcademicRiskLevel, Long> distribution = new LinkedHashMap<>();
        for (AcademicRiskLevel level : AcademicRiskLevel.values()) {
            distribution.put(level, all.stream().filter(i -> i.riskLevel() == level).count());
        }

        List<Double> markValues = all.stream()
                .map(AcademicInsightResponse::averageMarksPercentage)
                .filter(java.util.Objects::nonNull)
                .toList();
        Double avgMarks = markValues.isEmpty() ? null
                : Math.round((markValues.stream().mapToDouble(Double::doubleValue).average().orElse(0.0)) * 10.0) / 10.0;

        List<Double> attendanceValues = all.stream()
                .map(AcademicInsightResponse::attendanceRatePercentage)
                .filter(java.util.Objects::nonNull)
                .toList();
        Double avgAttendance = attendanceValues.isEmpty() ? null
                : Math.round((attendanceValues.stream().mapToDouble(Double::doubleValue).average().orElse(0.0)) * 10.0) / 10.0;

        int openInterventions = (int) interventionService.getInterventionsForSchool().stream()
                .filter(i -> "OPEN".equalsIgnoreCase(i.getStatus()) || "IN_PROGRESS".equalsIgnoreCase(i.getStatus()))
                .count();

        return new SchoolAnalyticsResponse(
                TenantContext.getSchoolId(),
                all.size(),
                avgMarks,
                avgAttendance,
                distribution,
                openInterventions,
                Instant.now()
        );
    }
}
