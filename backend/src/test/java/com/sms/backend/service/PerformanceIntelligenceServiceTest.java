package com.sms.backend.service;

import com.sms.backend.dto.AcademicInsightResponse;
import com.sms.backend.model.AcademicRiskLevel;
import com.sms.backend.model.Attendance;
import com.sms.backend.model.Marks;
import com.sms.backend.model.Student;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PerformanceIntelligenceServiceTest {

    @Mock private StudentService studentService;
    @Mock private MarksService marksService;
    @Mock private AttendanceService attendanceService;
    @Mock private StudentInterventionService interventionService;

    private PerformanceIntelligenceService intelligenceService;

    @BeforeEach
    void setUp() {
        intelligenceService = new PerformanceIntelligenceService(
                studentService, marksService, attendanceService, interventionService);
    }

    @Test
    void returnsInsufficientDataWhenNoMarksOrAttendanceExist() {
        Student student = new Student();
        student.setId("stu-1");
        student.setName("Alice");
        student.setSchoolId("school-a");
        when(studentService.requireEntity("stu-1")).thenReturn(student);
        when(marksService.getPublishedMarksByStudent("stu-1")).thenReturn(List.of());
        when(attendanceService.getAttendanceByStudentId("stu-1")).thenReturn(List.of());

        AcademicInsightResponse response = intelligenceService.evaluateStudent("stu-1");

        assertEquals(AcademicRiskLevel.INSUFFICIENT_DATA, response.riskLevel());
        assertNull(response.averageMarksPercentage());
        assertNull(response.attendanceRatePercentage());
        assertEquals("NO_RECORDS", response.dataCompleteness());
    }

    @Test
    void detectsElevatedConcernForLowMarksAndLowAttendance() {
        Student student = new Student();
        student.setId("stu-2");
        student.setName("Bob");
        student.setSchoolId("school-a");

        Marks m = new Marks();
        m.setSubject("Math");
        m.setMarks(40);
        m.setTotalMarks(100);

        Attendance a1 = new Attendance();
        a1.setStatus("ABSENT");
        Attendance a2 = new Attendance();
        a2.setStatus("ABSENT");

        when(studentService.requireEntity("stu-2")).thenReturn(student);
        when(marksService.getPublishedMarksByStudent("stu-2")).thenReturn(List.of(m));
        when(attendanceService.getAttendanceByStudentId("stu-2")).thenReturn(List.of(a1, a2));

        AcademicInsightResponse response = intelligenceService.evaluateStudent("stu-2");

        assertEquals(AcademicRiskLevel.ELEVATED_CONCERN, response.riskLevel());
        assertEquals(40.0, response.averageMarksPercentage());
        assertEquals(0.0, response.attendanceRatePercentage());
        assertFalse(response.observedIndicators().isEmpty());
        assertFalse(response.recommendations().isEmpty());
    }
}
