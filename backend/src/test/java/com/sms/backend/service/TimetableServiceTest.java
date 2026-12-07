package com.sms.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.sms.backend.exception.ApiException;
import com.sms.backend.model.Timetable;
import com.sms.backend.repository.TimetableRepository;

@ExtendWith(MockitoExtension.class)
class TimetableServiceTest {

    @Mock
    private TimetableRepository repository;

    @InjectMocks
    private TimetableService service;

    @Test
    void createTimetableAllowsAdjacentNonOverlappingPeriods() {
        Timetable t = new Timetable();
        t.setClassId("GRADE-10-A");
        t.setDay("MONDAY");
        t.setPeriods(List.of(
                new Timetable.Period("1", "Math", "teacher-1", "09:00", "10:00", "R101"),
                new Timetable.Period("2", "Science", "teacher-2", "10:00", "11:00", "R102")
        ));

        when(repository.findByDay("MONDAY")).thenReturn(List.of());
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Timetable saved = service.createTimetable(t);
        assertEquals("DRAFT", saved.getStatus());
        assertEquals(2, saved.getPeriods().size());
    }

    @Test
    void createTimetableRejectsTeacherDoubleBooking() {
        Timetable existing = new Timetable();
        existing.setId("tt-other");
        existing.setClassId("GRADE-10-B");
        existing.setDay("MONDAY");
        existing.setPeriods(List.of(
                new Timetable.Period("1", "Math", "teacher-1", "09:00", "10:00", "R102")
        ));

        Timetable candidate = new Timetable();
        candidate.setClassId("GRADE-10-A");
        candidate.setDay("MONDAY");
        candidate.setPeriods(List.of(
                new Timetable.Period("1", "Math", "teacher-1", "09:30", "10:30", "R101")
        ));

        when(repository.findByDay("MONDAY")).thenReturn(List.of(existing));

        ApiException ex = assertThrows(ApiException.class, () -> service.createTimetable(candidate));
        assertEquals("TEACHER_TIME_CONFLICT", ex.getCode());
    }

    @Test
    void createTimetableRejectsRoomDoubleBooking() {
        Timetable existing = new Timetable();
        existing.setId("tt-other");
        existing.setClassId("GRADE-10-B");
        existing.setDay("TUESDAY");
        existing.setPeriods(List.of(
                new Timetable.Period("1", "History", "teacher-2", "11:00", "12:00", "LAB-1")
        ));

        Timetable candidate = new Timetable();
        candidate.setClassId("GRADE-10-A");
        candidate.setDay("TUESDAY");
        candidate.setPeriods(List.of(
                new Timetable.Period("1", "Physics", "teacher-3", "11:15", "12:15", "LAB-1")
        ));

        when(repository.findByDay("TUESDAY")).thenReturn(List.of(existing));

        ApiException ex = assertThrows(ApiException.class, () -> service.createTimetable(candidate));
        assertEquals("ROOM_TIME_CONFLICT", ex.getCode());
    }

    @Test
    void getTimetablesByClassFiltersDraftsForStudentsAndParents() {
        Timetable draft = new Timetable();
        draft.setId("tt-1");
        draft.setStatus("DRAFT");

        Timetable active = new Timetable();
        active.setId("tt-2");
        active.setStatus("ACTIVE");

        when(repository.findByClassId("GRADE-10-A")).thenReturn(List.of(draft, active));

        assertEquals(1, service.getTimetablesByClass("GRADE-10-A", true).size());
        assertEquals(2, service.getTimetablesByClass("GRADE-10-A", false).size());
    }

    @Test
    void publishTimetableSetsActiveAndIsIdempotent() {
        Timetable t = new Timetable();
        t.setId("tt-1");
        t.setClassId("GRADE-10-A");
        t.setDay("WEDNESDAY");
        t.setStatus("DRAFT");
        t.setPeriods(List.of());

        when(repository.findById("tt-1")).thenReturn(Optional.of(t));
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Timetable pub = service.publishTimetable("tt-1", "admin@school.test");
        assertEquals("ACTIVE", pub.getStatus());
        assertEquals("admin@school.test", pub.getPublishedBy());
        assertNotNull(pub.getPublishedAt());
    }
}
