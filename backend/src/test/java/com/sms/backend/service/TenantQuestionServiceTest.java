package com.sms.backend.service;

import com.sms.backend.exception.ApiException;
import com.sms.backend.model.Question;
import com.sms.backend.repository.QuestionRepository;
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
class TenantQuestionServiceTest {

    @Mock
    private QuestionRepository questionRepository;

    private QuestionService questionService;

    @BeforeEach
    void setUp() {
        questionService = new QuestionService(questionRepository);
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void getQuestionByIdBlocksCrossTenantAccess() {
        TenantContext.setSchoolId("school-a");
        when(questionRepository.findByIdAndSchoolId("q-b", "school-a")).thenReturn(Optional.empty());

        assertThrows(ApiException.class, () -> questionService.getQuestionById("q-b"));
        verify(questionRepository).findByIdAndSchoolId("q-b", "school-a");
        verify(questionRepository, never()).findById("q-b");
    }

    @Test
    void getQuestionsByExamScopesToActiveTenant() {
        TenantContext.setSchoolId("school-a");
        Question q = new Question();
        q.setId("q-1");
        q.setSchoolId("school-a");
        when(questionRepository.findByExamIdAndSchoolId("exam-1", "school-a")).thenReturn(List.of(q));

        List<Question> result = questionService.getQuestionsByExam("exam-1");

        assertEquals(1, result.size());
        verify(questionRepository).findByExamIdAndSchoolId("exam-1", "school-a");
    }
}
