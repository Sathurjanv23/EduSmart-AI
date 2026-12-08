package com.sms.backend.service;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import com.sms.backend.exception.ApiException;
import com.sms.backend.model.Timetable;
import com.sms.backend.repository.TimetableRepository;
import com.sms.backend.security.TenantContext;

@Service
public class TimetableService {

    private final TimetableRepository timetableRepository;

    public TimetableService(TimetableRepository timetableRepository) {
        this.timetableRepository = timetableRepository;
    }

    public Timetable createTimetable(Timetable timetable) {
        timetable.setSchoolId(TenantContext.getSchoolId());
        validatePeriodsAndConflicts(timetable, null);
        timetable.setStatus("DRAFT");
        timetable.setCreatedAt(LocalDateTime.now());
        timetable.setUpdatedAt(LocalDateTime.now());
        return timetableRepository.save(timetable);
    }

    public Timetable updateTimetable(String id, Timetable timetable) {
        Timetable existing = requireById(id);
        timetable.setClassId(timetable.getClassId() != null ? timetable.getClassId() : existing.getClassId());
        timetable.setDay(timetable.getDay() != null ? timetable.getDay() : existing.getDay());
        validatePeriodsAndConflicts(timetable, id);

        existing.setDay(timetable.getDay());
        existing.setTerm(timetable.getTerm());
        existing.setAcademicYear(timetable.getAcademicYear());
        existing.setPeriods(timetable.getPeriods());
        if (timetable.getStatus() != null) {
            existing.setStatus(timetable.getStatus());
        }
        existing.setUpdatedAt(LocalDateTime.now());
        return timetableRepository.save(existing);
    }

    public Timetable getTimetableById(String id) {
        return requireById(id);
    }

    public List<Timetable> getTimetablesByClass(String classId, boolean publishedOnly) {
        String schoolId = TenantContext.getSchoolId();
        List<Timetable> all = schoolId != null
                ? timetableRepository.findByClassIdAndSchoolId(classId, schoolId)
                : timetableRepository.findByClassId(classId);
        if (!publishedOnly) {
            return all;
        }
        return all.stream().filter(t -> "ACTIVE".equals(t.getStatus())).toList();
    }

    public List<Timetable> getTimetablesByDay(String day) {
        return timetableRepository.findByDay(day);
    }

    public Timetable getTimetableByClassAndDay(String classId, String day, boolean publishedOnly) {
        Timetable timetable = timetableRepository.findByClassIdAndDay(classId, day);
        if (timetable == null || (publishedOnly && !"ACTIVE".equals(timetable.getStatus()))) {
            throw ApiException.notFound("Timetable");
        }
        return timetable;
    }

    public List<Timetable> getTimetablesForTeacher(String teacherId) {
        String schoolId = TenantContext.getSchoolId();
        List<Timetable> all = schoolId != null
                ? timetableRepository.findBySchoolId(schoolId)
                : timetableRepository.findAll();
        List<Timetable> matched = new ArrayList<>();
        for (Timetable t : all) {
            if (!"ACTIVE".equals(t.getStatus()) || t.getPeriods() == null) continue;
            boolean hasTeacher = t.getPeriods().stream()
                    .anyMatch(p -> teacherId.equalsIgnoreCase(p.teacherId));
            if (hasTeacher) {
                matched.add(t);
            }
        }
        return matched;
    }

    public Timetable publishTimetable(String id, String publishedBy) {
        Timetable timetable = requireById(id);
        validatePeriodsAndConflicts(timetable, id);
        if ("ACTIVE".equals(timetable.getStatus())) {
            return timetable; // Idempotent retry
        }
        timetable.setStatus("ACTIVE");
        timetable.setPublishedAt(LocalDateTime.now());
        timetable.setPublishedBy(publishedBy);
        timetable.setUpdatedAt(LocalDateTime.now());
        return timetableRepository.save(timetable);
    }

    public void deleteTimetable(String id) {
        timetableRepository.delete(requireById(id));
    }

    public List<Timetable> getTimetablesByAcademicYear(String classId, String year) {
        return timetableRepository.findByClassIdAndAcademicYear(classId, year);
    }

    /**
     * Validates period time ranges, intra-timetable overlaps, and cross-class
     * teacher/room double-booking on the same day. Adjacent periods (e.g. 09:00-10:00 and 10:00-11:00)
     * are allowed.
     */
    void validatePeriodsAndConflicts(Timetable candidate, String excludeId) {
        List<Timetable.Period> periods = candidate.getPeriods();
        if (periods == null || periods.isEmpty()) {
            return;
        }

        // 1. Validate each period's time range & intra-day class overlap
        for (int i = 0; i < periods.size(); i++) {
            Timetable.Period p1 = periods.get(i);
            LocalTime s1 = parseTime(p1.startTime);
            LocalTime e1 = parseTime(p1.endTime);
            if (!s1.isBefore(e1)) {
                throw ApiException.badRequest("INVALID_PERIOD_TIME",
                        "Period " + p1.periodNumber + " startTime must be before endTime.");
            }
            for (int j = i + 1; j < periods.size(); j++) {
                Timetable.Period p2 = periods.get(j);
                LocalTime s2 = parseTime(p2.startTime);
                LocalTime e2 = parseTime(p2.endTime);
                if (overlaps(s1, e1, s2, e2)) {
                    throw ApiException.conflict("CLASS_PERIOD_OVERLAP",
                            "Class period " + p1.periodNumber + " overlaps with period " + p2.periodNumber + ".");
                }
            }
        }

        // 2. Cross-class teacher & room double-booking on the same day
        if (candidate.getDay() == null || candidate.getDay().isBlank()) {
            return;
        }
        List<Timetable> sameDay = timetableRepository.findByDay(candidate.getDay());
        for (Timetable other : sameDay) {
            if (excludeId != null && excludeId.equals(other.getId())) continue;
            if (other.getPeriods() == null) continue;
            for (Timetable.Period p1 : periods) {
                LocalTime s1 = parseTime(p1.startTime);
                LocalTime e1 = parseTime(p1.endTime);
                for (Timetable.Period p2 : other.getPeriods()) {
                    LocalTime s2 = parseTime(p2.startTime);
                    LocalTime e2 = parseTime(p2.endTime);
                    if (!overlaps(s1, e1, s2, e2)) continue;

                    if (p1.teacherId != null && !p1.teacherId.isBlank()
                            && p1.teacherId.equalsIgnoreCase(p2.teacherId)) {
                        throw ApiException.conflict("TEACHER_TIME_CONFLICT",
                                "Teacher " + p1.teacherId + " is already scheduled in class "
                                        + other.getClassId() + " during " + p1.startTime + "-" + p1.endTime + ".");
                    }
                    if (p1.room != null && !p1.room.isBlank()
                            && p1.room.equalsIgnoreCase(p2.room)) {
                        throw ApiException.conflict("ROOM_TIME_CONFLICT",
                                "Room " + p1.room + " is already booked for class "
                                        + other.getClassId() + " during " + p1.startTime + "-" + p1.endTime + ".");
                    }
                }
            }
        }
    }

    private LocalTime parseTime(String time) {
        try {
            return LocalTime.parse(time.trim());
        } catch (NullPointerException | DateTimeParseException ex) {
            throw ApiException.badRequest("INVALID_TIME_FORMAT", "Time must be in HH:mm format.");
        }
    }

    private boolean overlaps(LocalTime s1, LocalTime e1, LocalTime s2, LocalTime e2) {
        return s1.isBefore(e2) && s2.isBefore(e1);
    }

    private Timetable requireById(String id) {
        String schoolId = TenantContext.getSchoolId();
        if (schoolId != null) {
            return timetableRepository.findByIdAndSchoolId(id, schoolId)
                    .orElseThrow(() -> ApiException.notFound("Timetable"));
        }
        return timetableRepository.findById(id).orElseThrow(() -> ApiException.notFound("Timetable"));
    }
}
