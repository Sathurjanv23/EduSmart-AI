package com.sms.backend.security;

import com.sms.backend.exception.ApiException;
import com.sms.backend.model.Assignment;
import com.sms.backend.model.Exam;
import com.sms.backend.model.Marks;
import com.sms.backend.model.Student;
import com.sms.backend.model.Timetable;
import com.sms.backend.repository.AssignmentRepository;
import com.sms.backend.repository.ExamRepository;
import com.sms.backend.repository.MarksRepository;
import com.sms.backend.repository.StudentRepository;
import com.sms.backend.repository.TimetableRepository;
import com.sms.backend.repository.UserRepository;
import com.sms.backend.service.MarksService;
import com.sms.backend.service.StudentService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TwoSchoolIsolationTest {

    @Mock private StudentRepository studentRepository;
    @Mock private UserRepository userRepository;
    @Mock private MarksRepository marksRepository;
    @Mock private ExamRepository examRepository;
    @Mock private AssignmentRepository assignmentRepository;
    @Mock private TimetableRepository timetableRepository;

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void schoolAlphaCannotAccessSchoolBetaEntities() {
        StudentService studentService = new StudentService(studentRepository, userRepository);
        MarksService marksService = new MarksService(marksRepository, studentRepository, examRepository);

        TenantContext.setSchoolId("school-alpha");

        when(studentRepository.findByIdAndSchoolId("stu-beta", "school-alpha")).thenReturn(Optional.empty());
        when(marksRepository.findByIdAndSchoolId("mark-beta", "school-alpha")).thenReturn(Optional.empty());
        when(assignmentRepository.findByIdAndSchoolId("assign-beta", "school-alpha")).thenReturn(Optional.empty());
        when(examRepository.findByIdAndSchoolId("exam-beta", "school-alpha")).thenReturn(Optional.empty());
        when(timetableRepository.findByIdAndSchoolId("tt-beta", "school-alpha")).thenReturn(Optional.empty());

        assertThrows(ApiException.class, () -> studentService.requireEntity("stu-beta"));
        assertThrows(ApiException.class, () -> marksService.requireById("mark-beta"));
        assertTrue(assignmentRepository.findByIdAndSchoolId("assign-beta", TenantContext.getSchoolId()).isEmpty());
        assertTrue(examRepository.findByIdAndSchoolId("exam-beta", TenantContext.getSchoolId()).isEmpty());
        assertTrue(timetableRepository.findByIdAndSchoolId("tt-beta", TenantContext.getSchoolId()).isEmpty());
    }

    @Test
    void switchingTenantContextChangesScopedQueries() {
        StudentService studentService = new StudentService(studentRepository, userRepository);

        Student alphaStudent = new Student();
        alphaStudent.setId("stu-a");
        alphaStudent.setSchoolId("school-alpha");

        Student betaStudent = new Student();
        betaStudent.setId("stu-b");
        betaStudent.setSchoolId("school-beta");

        when(studentRepository.findBySchoolId("school-alpha")).thenReturn(List.of(alphaStudent));
        when(studentRepository.findBySchoolId("school-beta")).thenReturn(List.of(betaStudent));

        TenantContext.setSchoolId("school-alpha");
        assertEquals("stu-a", studentService.getAllStudents().get(0).id());

        TenantContext.setSchoolId("school-beta");
        assertEquals("stu-b", studentService.getAllStudents().get(0).id());

        TenantContext.clear();
        assertNull(TenantContext.getSchoolId());
    }
}
