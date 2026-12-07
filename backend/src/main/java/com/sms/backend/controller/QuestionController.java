package com.sms.backend.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.sms.backend.dto.QuestionDTO;
import com.sms.backend.dto.QuestionViewDTO;
import com.sms.backend.exception.ApiException;
import com.sms.backend.model.Exam;
import com.sms.backend.model.Question;
import com.sms.backend.security.AcademicAccessService;
import com.sms.backend.service.ExamService;
import com.sms.backend.service.QuestionService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/questions")
public class QuestionController {

    private final QuestionService questionService;
    private final ExamService examService;
    private final AcademicAccessService accessService;

    public QuestionController(
            QuestionService questionService,
            ExamService examService,
            AcademicAccessService accessService) {
        this.questionService = questionService;
        this.examService = examService;
        this.accessService = accessService;
    }

    @PostMapping
    public ResponseEntity<Question> createQuestion(
            @Valid @RequestBody QuestionDTO dto,
            Authentication authentication) {
        Exam exam = examService.requireById(dto.getExamId());
        authorizeTeacherOrAdmin(authentication, exam);
        return ResponseEntity.ok(questionService.createQuestion(dto));
    }

    @GetMapping("/exam/{examId}")
    public ResponseEntity<List<QuestionViewDTO>> getQuestionsByExam(
            @PathVariable String examId,
            Authentication authentication) {
        Exam exam = examService.requireById(examId);
        accessService.requireClassReadAccess(authentication, exam.getClassId());
        boolean isStaff = isStaff(authentication);
        if (accessService.hasAuthority(authentication, "TEACHER")) {
            accessService.requireTeacherSubject(authentication, exam.getSubject());
        } else if (!isStaff && !"PUBLISHED".equals(exam.getStatus())) {
            throw ApiException.notFound("Exam");
        }
        List<QuestionViewDTO> views = questionService.getQuestionsByExam(examId).stream()
                .map(q -> QuestionViewDTO.from(q, isStaff))
                .toList();
        return ResponseEntity.ok(views);
    }

    @GetMapping("/{id}")
    public ResponseEntity<QuestionViewDTO> getQuestionById(
            @PathVariable String id,
            Authentication authentication) {
        Question question = questionService.getQuestionById(id);
        Exam exam = examService.requireById(question.getExamId());
        accessService.requireClassReadAccess(authentication, exam.getClassId());
        boolean isStaff = isStaff(authentication);
        if (accessService.hasAuthority(authentication, "TEACHER")) {
            accessService.requireTeacherSubject(authentication, exam.getSubject());
        } else if (!isStaff && !"PUBLISHED".equals(exam.getStatus())) {
            throw ApiException.notFound("Question");
        }
        return ResponseEntity.ok(QuestionViewDTO.from(question, isStaff));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Question> updateQuestion(
            @PathVariable String id,
            @Valid @RequestBody QuestionDTO dto,
            Authentication authentication) {
        Question existing = questionService.getQuestionById(id);
        Exam exam = examService.requireById(existing.getExamId());
        authorizeTeacherOrAdmin(authentication, exam);
        return ResponseEntity.ok(questionService.updateQuestion(id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteQuestion(
            @PathVariable String id,
            Authentication authentication) {
        Question existing = questionService.getQuestionById(id);
        Exam exam = examService.requireById(existing.getExamId());
        authorizeTeacherOrAdmin(authentication, exam);
        questionService.deleteQuestion(id);
        return ResponseEntity.ok("Question deleted successfully");
    }

    @PostMapping("/{questionId}/check-answer")
    public ResponseEntity<Boolean> checkAnswer(
            @PathVariable String questionId,
            @RequestParam String answer,
            Authentication authentication) {
        Question existing = questionService.getQuestionById(questionId);
        Exam exam = examService.requireById(existing.getExamId());
        authorizeTeacherOrAdmin(authentication, exam);
        return ResponseEntity.ok(questionService.checkAnswer(questionId, answer));
    }

    private void authorizeTeacherOrAdmin(Authentication authentication, Exam exam) {
        if (accessService.hasAuthority(authentication, "ADMIN")) {
            return;
        }
        accessService.requireTeacherClass(authentication, exam.getClassId());
        accessService.requireTeacherSubject(authentication, exam.getSubject());
    }

    private boolean isStaff(Authentication authentication) {
        return accessService.hasAuthority(authentication, "ADMIN")
                || accessService.hasAuthority(authentication, "TEACHER");
    }
}
