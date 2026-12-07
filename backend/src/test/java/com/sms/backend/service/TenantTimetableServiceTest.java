package com.sms.backend.service;

import com.sms.backend.exception.ApiException;
import com.sms.backend.model.Timetable;
import com.sms.backend.repository.TimetableRepository;
import com.sms.backend.security.TenantContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TenantTimetableServiceTest {

    @Mock
    private TimetableRepository timetableRepository;

    private TimetableService timetableService;

    @BeforeEach
    void setUp() {
        timetableService = new TimetableService(timetableRepository);
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void getTimetableByIdBlocksCrossTenantAccess() {
        TenantContext.setSchoolId("school-a");
        when(timetableRepository.findByIdAndSchoolId("tt-b", "school-a")).thenReturn(Optional.empty());

        assertThrows(ApiException.class, () -> timetableService.getTimetableById("tt-b"));
        verify(timetableRepository).findByIdAndSchoolId("tt-b", "school-a");
        verify(timetableRepository, never()).findById("tt-b");
    }

    @Test
    void getTimetablesByClassScopesToActiveTenant() {
        TenantContext.setSchoolId("school-a");
        Timetable t = new Timetable();
        t.setId("tt-1");
        t.setStatus("ACTIVE");
        when(timetableRepository.findByClassIdAndSchoolId("10-A", "school-a")).thenReturn(List.of(t));

        List<Timetable> result = timetableService.getTimetablesByClass("10-A", true);

        assertEquals(1, result.size());
        verify(timetableRepository).findByClassIdAndSchoolId("10-A", "school-a");
    }
}
