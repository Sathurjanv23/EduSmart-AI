package com.sms.backend.controller;

import com.sms.backend.dto.AcademicInsightResponse;
import com.sms.backend.dto.InterventionRequest;
import com.sms.backend.dto.SchoolAnalyticsResponse;
import com.sms.backend.model.StudentIntervention;
import com.sms.backend.security.AcademicAccessService;
import com.sms.backend.service.PerformanceIntelligenceService;
import com.sms.backend.service.StudentInterventionService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/intelligence")
public class AcademicIntelligenceController {

    private final PerformanceIntelligenceService intelligenceService;
    private final StudentInterventionService interventionService;
    private final AcademicAccessService accessService;

    public AcademicIntelligenceController(
            PerformanceIntelligenceService intelligenceService,
            StudentInterventionService interventionService,
            AcademicAccessService accessService) {
        this.intelligenceService = intelligenceService;
        this.interventionService = interventionService;
        this.accessService = accessService;
    }

    @GetMapping("/students/{studentId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER', 'STUDENT', 'PARENT')")
    public ResponseEntity<AcademicInsightResponse> getStudentInsights(
            @PathVariable String studentId,
            Authentication authentication) {
        accessService.requireStudentAccess(authentication, studentId);
        return ResponseEntity.ok(intelligenceService.evaluateStudent(studentId));
    }

    @GetMapping("/students/{studentId}/interventions")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER', 'STUDENT', 'PARENT')")
    public ResponseEntity<List<StudentIntervention>> getStudentInterventions(
            @PathVariable String studentId,
            Authentication authentication) {
        accessService.requireStudentAccess(authentication, studentId);
        boolean includePrivateNotes = accessService.hasAuthority(authentication, "ADMIN")
                || accessService.hasAuthority(authentication, "TEACHER");
        return ResponseEntity.ok(interventionService.getInterventionsForStudent(studentId, includePrivateNotes));
    }

    @PostMapping("/interventions")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public ResponseEntity<StudentIntervention> createIntervention(
            @Valid @RequestBody InterventionRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(interventionService.createIntervention(request, authentication.getName()));
    }

    @PutMapping("/interventions/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public ResponseEntity<StudentIntervention> updateIntervention(
            @PathVariable String id,
            @Valid @RequestBody InterventionRequest request) {
        return ResponseEntity.ok(interventionService.updateIntervention(id, request));
    }

    @GetMapping("/school/interventions")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public ResponseEntity<List<StudentIntervention>> getSchoolInterventions() {
        return ResponseEntity.ok(interventionService.getInterventionsForSchool());
    }

    @GetMapping("/classes/{classId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TEACHER')")
    public ResponseEntity<List<AcademicInsightResponse>> getClassInsights(
            @PathVariable String classId,
            Authentication authentication) {
        accessService.requireTeacherClass(authentication, classId);
        return ResponseEntity.ok(intelligenceService.getClassInsights(classId));
    }

    @GetMapping("/school/analytics")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<SchoolAnalyticsResponse> getSchoolAnalytics() {
        return ResponseEntity.ok(intelligenceService.getSchoolAnalytics());
    }
}
