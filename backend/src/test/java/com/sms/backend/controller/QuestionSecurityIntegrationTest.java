package com.sms.backend.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sms.backend.dto.QuestionDTO;
import com.sms.backend.exception.ApiException;
import com.sms.backend.model.Exam;
import com.sms.backend.model.Question;
import com.sms.backend.security.AcademicAccessService;
import com.sms.backend.service.ExamService;
import com.sms.backend.service.QuestionService;

@SpringBootTest
@AutoConfigureMockMvc
class QuestionSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private QuestionService questionService;

    @MockitoBean
    private ExamService examService;

    @MockitoBean
    private AcademicAccessService accessService;

    @Test
    @DisplayName("Assigned teacher creates question and sees answer key")
    @WithMockUser(username = "teacher@school.test", authorities = { "TEACHER" })
    void assignedTeacherCreatesQuestion() throws Exception {
        Exam exam = sampleExam("PUBLISHED");
        Question q = sampleQuestion();

        when(examService.requireById("exam-1")).thenReturn(exam);
        when(questionService.createQuestion(any())).thenReturn(q);

        QuestionDTO dto = new QuestionDTO();
        dto.setExamId("exam-1");
        dto.setQuestionText("What is 2+2?");
        dto.setQuestionType("MCQ");
        dto.setOptions(List.of("3", "4", "5"));
        dto.setCorrectAnswer("4");
        dto.setMarks(5);

        mockMvc.perform(post("/api/questions")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correctAnswer").value("4"));
    }

    @Test
    @DisplayName("Unassigned teacher is rejected with 403 Forbidden")
    @WithMockUser(username = "other@school.test", authorities = { "TEACHER" })
    void unassignedTeacherRejected() throws Exception {
        Exam exam = sampleExam("PUBLISHED");
        when(examService.requireById("exam-1")).thenReturn(exam);
        doThrow(ApiException.forbidden("Not assigned to class"))
                .when(accessService).requireTeacherClass(any(), eq("GRADE-10-A"));

        QuestionDTO dto = new QuestionDTO();
        dto.setExamId("exam-1");
        dto.setQuestionText("Q?");
        dto.setQuestionType("MCQ");
        dto.setCorrectAnswer("A");
        dto.setMarks(5);

        mockMvc.perform(post("/api/questions")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Student viewing published exam questions has correctAnswer stripped")
    @WithMockUser(username = "student@school.test", authorities = { "STUDENT" })
    void studentDoesNotSeeCorrectAnswer() throws Exception {
        Exam exam = sampleExam("PUBLISHED");
        Question q = sampleQuestion();

        when(examService.requireById("exam-1")).thenReturn(exam);
        when(accessService.hasAuthority(any(), eq("TEACHER"))).thenReturn(false);
        when(accessService.hasAuthority(any(), eq("ADMIN"))).thenReturn(false);
        when(questionService.getQuestionsByExam("exam-1")).thenReturn(List.of(q));

        mockMvc.perform(get("/api/questions/exam/exam-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].questionText").value("What is 2+2?"))
                .andExpect(jsonPath("$[0].correctAnswer").value(Matchers.nullValue()));
    }

    @Test
    @DisplayName("Student viewing draft exam questions receives 404 Not Found")
    @WithMockUser(username = "student@school.test", authorities = { "STUDENT" })
    void studentCannotViewDraftExamQuestions() throws Exception {
        Exam exam = sampleExam("DRAFT");
        when(examService.requireById("exam-1")).thenReturn(exam);
        when(accessService.hasAuthority(any(), eq("TEACHER"))).thenReturn(false);
        when(accessService.hasAuthority(any(), eq("ADMIN"))).thenReturn(false);

        mockMvc.perform(get("/api/questions/exam/exam-1"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Student cannot check-answer or create question")
    @WithMockUser(username = "student@school.test", authorities = { "STUDENT" })
    void studentCannotCheckAnswer() throws Exception {
        Exam exam = sampleExam("PUBLISHED");
        Question q = sampleQuestion();
        when(questionService.getQuestionById("q-1")).thenReturn(q);
        when(examService.requireById("exam-1")).thenReturn(exam);
        doThrow(ApiException.forbidden("TEACHER access required"))
                .when(accessService).requireTeacherClass(any(), eq("GRADE-10-A"));

        mockMvc.perform(post("/api/questions/q-1/check-answer")
                .param("answer", "4")
                .with(csrf()))
                .andExpect(status().isForbidden());
    }

    private Exam sampleExam(String status) {
        Exam exam = new Exam();
        exam.setId("exam-1");
        exam.setClassId("GRADE-10-A");
        exam.setSubject("Mathematics");
        exam.setStatus(status);
        return exam;
    }

    private Question sampleQuestion() {
        Question q = new Question();
        q.setId("q-1");
        q.setExamId("exam-1");
        q.setQuestionText("What is 2+2?");
        q.setQuestionType("MCQ");
        q.setOptions(List.of("3", "4", "5"));
        q.setCorrectAnswer("4");
        q.setMarks(5);
        return q;
    }
}
