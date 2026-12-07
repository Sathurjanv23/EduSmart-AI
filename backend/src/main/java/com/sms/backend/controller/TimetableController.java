package com.sms.backend.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sms.backend.model.Timetable;
import com.sms.backend.security.AcademicAccessService;
import com.sms.backend.service.TimetableService;

@RestController
@RequestMapping("/api/timetables")
public class TimetableController {

    private final TimetableService timetableService;
    private final AcademicAccessService accessService;

    public TimetableController(TimetableService timetableService, AcademicAccessService accessService) {
        this.timetableService = timetableService;
        this.accessService = accessService;
    }

    @PostMapping
    public ResponseEntity<Timetable> createTimetable(
            @RequestBody Timetable timetable,
            Authentication authentication) {
        accessService.requireAdmin(authentication);
        return ResponseEntity.ok(timetableService.createTimetable(timetable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Timetable> getTimetable(
            @PathVariable String id,
            Authentication authentication) {
        Timetable timetable = timetableService.getTimetableById(id);
        accessService.requireClassReadAccess(authentication, timetable.getClassId());
        if (!isStaff(authentication) && !"ACTIVE".equals(timetable.getStatus())) {
            throw com.sms.backend.exception.ApiException.notFound("Timetable");
        }
        return ResponseEntity.ok(timetable);
    }

    @GetMapping("/class/{classId}")
    public ResponseEntity<List<Timetable>> getTimetablesByClass(
            @PathVariable String classId,
            Authentication authentication) {
        accessService.requireClassReadAccess(authentication, classId);
        boolean publishedOnly = !isStaff(authentication);
        return ResponseEntity.ok(timetableService.getTimetablesByClass(classId, publishedOnly));
    }

    @GetMapping("/day/{day}")
    public ResponseEntity<List<Timetable>> getTimetablesByDay(
            @PathVariable String day,
            Authentication authentication) {
        accessService.requireStaff(authentication);
        return ResponseEntity.ok(timetableService.getTimetablesByDay(day));
    }

    @GetMapping("/class/{classId}/day/{day}")
    public ResponseEntity<Timetable> getTimetableByClassAndDay(
            @PathVariable String classId,
            @PathVariable String day,
            Authentication authentication) {
        accessService.requireClassReadAccess(authentication, classId);
        boolean publishedOnly = !isStaff(authentication);
        return ResponseEntity.ok(timetableService.getTimetableByClassAndDay(classId, day, publishedOnly));
    }

    @GetMapping("/teacher/me")
    public ResponseEntity<List<Timetable>> getMyTeachingTimetable(Authentication authentication) {
        return ResponseEntity.ok(timetableService.getTimetablesForTeacher(authentication.getName()));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Timetable> updateTimetable(
            @PathVariable String id,
            @RequestBody Timetable timetable,
            Authentication authentication) {
        accessService.requireAdmin(authentication);
        return ResponseEntity.ok(timetableService.updateTimetable(id, timetable));
    }

    @PostMapping("/{id}/publish")
    public ResponseEntity<Timetable> publishTimetable(
            @PathVariable String id,
            Authentication authentication) {
        accessService.requireAdmin(authentication);
        return ResponseEntity.ok(timetableService.publishTimetable(id, authentication.getName()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteTimetable(
            @PathVariable String id,
            Authentication authentication) {
        accessService.requireAdmin(authentication);
        timetableService.deleteTimetable(id);
        return ResponseEntity.ok("Timetable deleted successfully");
    }

    private boolean isStaff(Authentication authentication) {
        return accessService.hasAuthority(authentication, "ADMIN")
                || accessService.hasAuthority(authentication, "TEACHER");
    }
}
