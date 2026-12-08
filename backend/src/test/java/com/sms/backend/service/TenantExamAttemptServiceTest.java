package com.sms.backend.service;

import com.sms.backend.exception.ApiException;
import com.sms.backend.repository.ExamAttemptRepository;
import com.sms.backend.security.TenantContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TenantExamAttemptServiceTest {

    @Mock private ExamAttemptRepository attemptRepository;
    @Mock private ExamService examService;
    @Mock private QuestionService questionService;

    private ExamAttemptService attemptService;

    @BeforeEach
    void setUp() {
        attemptService = new ExamAttemptService(attemptRepository, examService, questionService);
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void requireByIdBlocksCrossTenantAttemptAccess() {
        TenantContext.setSchoolId("school-a");
        when(attemptRepository.findByIdAndSchoolId("att-b", "school-a")).thenReturn(Optional.empty());

        assertThrows(ApiException.class, () -> attemptService.requireById("att-b"));
        verify(attemptRepository).findByIdAndSchoolId("att-b", "school-a");
        verify(attemptRepository, never()).findById("att-b");
    }
}
