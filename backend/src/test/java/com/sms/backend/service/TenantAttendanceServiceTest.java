package com.sms.backend.service;

import com.sms.backend.dto.AttendanceDTO;
import com.sms.backend.exception.ApiException;
import com.sms.backend.model.Attendance;
import com.sms.backend.repository.AttendanceRepository;
import com.sms.backend.repository.StudentRepository;
import com.sms.backend.security.TenantContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TenantAttendanceServiceTest {

    @Mock private AttendanceRepository attendanceRepository;
    @Mock private StudentRepository studentRepository;

    private AttendanceService attendanceService;

    @BeforeEach
    void setUp() {
        attendanceService = new AttendanceService(attendanceRepository, studentRepository);
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void getAllAttendanceScopesToActiveTenant() {
        TenantContext.setSchoolId("school-a");
        Attendance a = new Attendance();
        a.setId("att-1");
        a.setSchoolId("school-a");
        when(attendanceRepository.findBySchoolId("school-a")).thenReturn(List.of(a));

        List<Attendance> result = attendanceService.getAllAttendance();

        assertEquals(1, result.size());
        verify(attendanceRepository).findBySchoolId("school-a");
        verify(attendanceRepository, never()).findAll();
    }

    @Test
    void markAttendanceRejectsCrossTenantStudent() {
        TenantContext.setSchoolId("school-a");
        AttendanceDTO dto = new AttendanceDTO();
        dto.setStudentId("stu-b");
        dto.setClassId("10-A");
        dto.setAttendanceDate(LocalDate.now());
        dto.setStatus("PRESENT");

        when(studentRepository.findByIdAndSchoolId("stu-b", "school-a")).thenReturn(Optional.empty());

        assertThrows(ApiException.class, () -> attendanceService.markAttendance(dto, "teacher@schoola.edu"));
        verify(studentRepository).findByIdAndSchoolId("stu-b", "school-a");
        verify(attendanceRepository, never()).save(any());
    }
}
