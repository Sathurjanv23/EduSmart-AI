package com.sms.backend.service;

import com.sms.backend.dto.InterventionRequest;
import com.sms.backend.exception.ApiException;
import com.sms.backend.model.Student;
import com.sms.backend.model.StudentIntervention;
import com.sms.backend.repository.StudentInterventionRepository;
import com.sms.backend.security.TenantContext;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class StudentInterventionService {

    private final StudentInterventionRepository interventionRepository;
    private final StudentService studentService;

    public StudentInterventionService(
            StudentInterventionRepository interventionRepository,
            StudentService studentService) {
        this.interventionRepository = interventionRepository;
        this.studentService = studentService;
    }

    public StudentIntervention createIntervention(InterventionRequest request, String teacherEmail) {
        Student student = studentService.requireEntity(request.studentId());
        StudentIntervention intervention = new StudentIntervention();
        intervention.setSchoolId(student.getSchoolId() != null ? student.getSchoolId() : TenantContext.getSchoolId());
        intervention.setStudentId(student.getId());
        intervention.setTeacherEmail(teacherEmail);
        intervention.setTitle(request.title().trim());
        intervention.setActionPlan(request.actionPlan().trim());
        intervention.setPrivateNotes(request.privateNotes());
        intervention.setParentSummary(request.parentSummary());
        intervention.setStatus(request.status() != null && !request.status().isBlank() ? request.status().trim() : "OPEN");
        intervention.setFollowUpDate(request.followUpDate());
        intervention.setCreatedAt(LocalDateTime.now());
        intervention.setUpdatedAt(LocalDateTime.now());
        return interventionRepository.save(intervention);
    }

    public List<StudentIntervention> getInterventionsForStudent(String studentId, boolean includePrivateNotes) {
        String schoolId = TenantContext.getSchoolId();
        List<StudentIntervention> list = schoolId != null
                ? interventionRepository.findByStudentIdAndSchoolIdOrderByCreatedAtDesc(studentId, schoolId)
                : interventionRepository.findByStudentIdOrderByCreatedAtDesc(studentId);
        if (includePrivateNotes) {
            return list;
        }
        return list.stream().map(this::redactPrivateNotes).toList();
    }

    public List<StudentIntervention> getInterventionsForSchool() {
        String schoolId = TenantContext.getSchoolId();
        return schoolId != null
                ? interventionRepository.findBySchoolIdOrderByCreatedAtDesc(schoolId)
                : interventionRepository.findAll();
    }

    public StudentIntervention updateIntervention(String id, InterventionRequest request) {
        StudentIntervention existing = requireById(id);
        existing.setTitle(request.title().trim());
        existing.setActionPlan(request.actionPlan().trim());
        existing.setPrivateNotes(request.privateNotes());
        existing.setParentSummary(request.parentSummary());
        if (request.status() != null && !request.status().isBlank()) {
            existing.setStatus(request.status().trim());
        }
        existing.setFollowUpDate(request.followUpDate());
        existing.setUpdatedAt(LocalDateTime.now());
        return interventionRepository.save(existing);
    }

    public StudentIntervention requireById(String id) {
        String schoolId = TenantContext.getSchoolId();
        if (schoolId != null) {
            return interventionRepository.findByIdAndSchoolId(id, schoolId)
                    .orElseThrow(() -> ApiException.notFound("Student intervention"));
        }
        return interventionRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Student intervention"));
    }

    private StudentIntervention redactPrivateNotes(StudentIntervention source) {
        StudentIntervention copy = new StudentIntervention();
        copy.setId(source.getId());
        copy.setSchoolId(source.getSchoolId());
        copy.setStudentId(source.getStudentId());
        copy.setTeacherEmail(source.getTeacherEmail());
        copy.setTitle(source.getTitle());
        copy.setActionPlan(source.getActionPlan());
        copy.setPrivateNotes(null);
        copy.setParentSummary(source.getParentSummary());
        copy.setStatus(source.getStatus());
        copy.setFollowUpDate(source.getFollowUpDate());
        copy.setCreatedAt(source.getCreatedAt());
        copy.setUpdatedAt(source.getUpdatedAt());
        return copy;
    }
}
