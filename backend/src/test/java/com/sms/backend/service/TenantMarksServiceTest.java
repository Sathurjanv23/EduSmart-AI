package com.sms.backend.service;

import com.sms.backend.exception.ApiException;
import com.sms.backend.model.Marks;
import com.sms.backend.repository.ExamRepository;
import com.sms.backend.repository.MarksRepository;
import com.sms.backend.repository.StudentRepository;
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
class TenantMarksServiceTest {

    @Mock
    private MarksRepository marksRepository;

    @Mock
    private StudentRepository studentRepository;

    @Mock
    private ExamRepository examRepository;

    private MarksService marksService;

    @BeforeEach
    void setUp() {
        marksService = new MarksService(marksRepository, studentRepository, examRepository);
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void getAllMarksScopesToActiveTenant() {
        TenantContext.setSchoolId("school-a");
        Marks m = new Marks();
        m.setId("mark-1");
        m.setSchoolId("school-a");
        when(marksRepository.findBySchoolId("school-a")).thenReturn(List.of(m));

        List<Marks> result = marksService.getAllMarks();

        assertEquals(1, result.size());
        verify(marksRepository).findBySchoolId("school-a");
        verify(marksRepository, never()).findAll();
    }

    @Test
    void requireByIdBlocksCrossTenantMarksAccess() {
        TenantContext.setSchoolId("school-a");
        when(marksRepository.findByIdAndSchoolId("mark-b", "school-a")).thenReturn(Optional.empty());

        assertThrows(ApiException.class, () -> marksService.requireById("mark-b"));
        verify(marksRepository).findByIdAndSchoolId("mark-b", "school-a");
        verify(marksRepository, never()).findById("mark-b");
    }

    @Test
    void getPublishedMarksByStudentScopesToActiveTenant() {
        TenantContext.setSchoolId("school-a");
        when(marksRepository.findByStudentIdAndStatusAndSchoolIdOrderByRecordedAtDesc(
            "stu-1", MarksService.STATUS_PUBLISHED, "school-a")).thenReturn(List.of());

        marksService.getPublishedMarksByStudent("stu-1");

        verify(marksRepository).findByStudentIdAndStatusAndSchoolIdOrderByRecordedAtDesc(
            "stu-1", MarksService.STATUS_PUBLISHED, "school-a");
    }
}
