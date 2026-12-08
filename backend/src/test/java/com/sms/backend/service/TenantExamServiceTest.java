package com.sms.backend.service;

import com.sms.backend.exception.ApiException;
import com.sms.backend.model.Exam;
import com.sms.backend.repository.ExamRepository;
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
class TenantExamServiceTest {

    @Mock
    private ExamRepository examRepository;

    private ExamService examService;

    @BeforeEach
    void setUp() {
        examService = new ExamService(examRepository);
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void requireByIdBlocksCrossTenantExam() {
        TenantContext.setSchoolId("school-a");
        when(examRepository.findByIdAndSchoolId("exam-b", "school-a")).thenReturn(Optional.empty());

        assertThrows(ApiException.class, () -> examService.requireById("exam-b"));
        verify(examRepository).findByIdAndSchoolId("exam-b", "school-a");
        verify(examRepository, never()).findById("exam-b");
    }

    @Test
    void getExamsByClassScopesToActiveTenant() {
        TenantContext.setSchoolId("school-a");
        Exam draft = new Exam();
        draft.setId("e1");
        draft.setStatus("DRAFT");
        Exam published = new Exam();
        published.setId("e2");
        published.setStatus("PUBLISHED");

        when(examRepository.findByClassIdAndSchoolId("10-A", "school-a")).thenReturn(List.of(draft, published));

        List<Exam> result = examService.getExamsByClass("10-A", true);

        assertEquals(1, result.size());
        assertEquals("e2", result.get(0).getId());
    }
}
