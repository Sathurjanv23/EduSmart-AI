package com.sms.backend.service;

import com.sms.backend.dto.StudentResponse;
import com.sms.backend.exception.ApiException;
import com.sms.backend.model.Student;
import com.sms.backend.repository.StudentRepository;
import com.sms.backend.repository.UserRepository;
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
class TenantStudentServiceTest {

    @Mock
    private StudentRepository studentRepository;

    @Mock
    private UserRepository userRepository;

    private StudentService studentService;

    @BeforeEach
    void setUp() {
        studentService = new StudentService(studentRepository, userRepository);
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void getAllStudentsScopesToActiveTenant() {
        TenantContext.setSchoolId("school-a");
        Student s = new Student();
        s.setId("stu-1");
        s.setSchoolId("school-a");
        s.setName("Alice");
        s.setEmail("alice@schoola.edu");
        when(studentRepository.findBySchoolId("school-a")).thenReturn(List.of(s));

        List<StudentResponse> result = studentService.getAllStudents();

        assertEquals(1, result.size());
        assertEquals("stu-1", result.get(0).id());
        verify(studentRepository).findBySchoolId("school-a");
        verify(studentRepository, never()).findAll();
    }

    @Test
    void requireEntityBlocksCrossTenantStudentAccess() {
        TenantContext.setSchoolId("school-a");
        when(studentRepository.findByIdAndSchoolId("stu-b", "school-a")).thenReturn(Optional.empty());

        assertThrows(ApiException.class, () -> studentService.requireEntity("stu-b"));
        verify(studentRepository).findByIdAndSchoolId("stu-b", "school-a");
        verify(studentRepository, never()).findById("stu-b");
    }

    @Test
    void requireByEmailBlocksCrossTenantStudentAccess() {
        TenantContext.setSchoolId("school-a");
        when(studentRepository.findByEmailAndSchoolId("bob@schoolb.edu", "school-a"))
            .thenReturn(Optional.empty());

        assertThrows(ApiException.class, () -> studentService.requireByEmail("bob@schoolb.edu"));
        verify(studentRepository).findByEmailAndSchoolId("bob@schoolb.edu", "school-a");
    }
}
