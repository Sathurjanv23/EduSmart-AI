package com.sms.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.sms.backend.exception.ApiException;
import com.sms.backend.model.Exam;
import com.sms.backend.model.ExamAttempt;
import com.sms.backend.model.Question;
import com.sms.backend.model.Student;
import com.sms.backend.repository.ExamAttemptRepository;

@ExtendWith(MockitoExtension.class)
class ExamAttemptServiceTest {

    @Mock
    private ExamAttemptRepository attemptRepository;

    @Mock
    private ExamService examService;

    @Mock
    private QuestionService questionService;

    @InjectMocks
    private ExamAttemptService service;

    @Test
    void startAttemptRejectsUnenrolledStudent() {
        Exam exam = activeExam();
        Student student = student("GRADE-11-B");
        when(examService.requireById("exam-1")).thenReturn(exam);

        assertThrows(ApiException.class, () -> service.startOrResumeAttempt("exam-1", student));
    }

    @Test
    void saveAnswersRejectsExpiredAttempt() {
        ExamAttempt attempt = new ExamAttempt();
        attempt.setId("att-1");
        attempt.setExamId("exam-1");
        attempt.setStudentId("stu-1");
        attempt.setStatus("IN_PROGRESS");
        attempt.setDeadline(LocalDateTime.now().minusMinutes(5));

        when(attemptRepository.findById("att-1")).thenReturn(Optional.of(attempt));
        when(questionService.getQuestionsByExam("exam-1")).thenReturn(List.of());
        when(attemptRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ApiException ex = assertThrows(ApiException.class,
                () -> service.saveAnswers("att-1", "stu-1", Map.of("q-1", "A")));
        assertEquals("ATTEMPT_EXPIRED", ex.getCode());
        assertEquals("GRADED", attempt.getStatus());
    }

    @Test
    void submitAttemptAutoGradesMcqAndTrueFalse() {
        ExamAttempt attempt = new ExamAttempt();
        attempt.setId("att-1");
        attempt.setExamId("exam-1");
        attempt.setStudentId("stu-1");
        attempt.setStatus("IN_PROGRESS");
        attempt.setAnswers(Map.of("q-1", "4", "q-2", "false"));

        Question q1 = question("q-1", "MCQ", "4", 5);
        Question q2 = question("q-2", "TRUE_FALSE", "true", 5);

        when(attemptRepository.findById("att-1")).thenReturn(Optional.of(attempt));
        when(questionService.getQuestionsByExam("exam-1")).thenReturn(List.of(q1, q2));
        when(attemptRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ExamAttempt submitted = service.submitAttempt("att-1", "stu-1");
        assertEquals("GRADED", submitted.getStatus());
        assertEquals(5, submitted.getTotalScore());
        assertEquals(5, submitted.getQuestionScores().get("q-1"));
        assertEquals(0, submitted.getQuestionScores().get("q-2"));
        assertNotNull(submitted.getSubmittedAt());
    }

    @Test
    void gradeAttemptRejectsPublishedResults() {
        ExamAttempt attempt = new ExamAttempt();
        attempt.setId("att-1");
        attempt.setStatus("PUBLISHED");
        when(attemptRepository.findById("att-1")).thenReturn(Optional.of(attempt));

        ApiException ex = assertThrows(ApiException.class,
                () -> service.gradeAttempt("att-1", Map.of("q-1", 5), null, "Edit", "teacher"));
        assertEquals("RESULTS_ALREADY_PUBLISHED", ex.getCode());
    }

    @Test
    void publishExamResultsIsIdempotent() {
        Exam exam = activeExam();
        ExamAttempt graded = new ExamAttempt();
        graded.setId("att-1");
        graded.setStatus("GRADED");

        when(examService.requireById("exam-1")).thenReturn(exam);
        when(attemptRepository.findByExamIdOrderBySubmittedAtDesc("exam-1")).thenReturn(List.of(graded));

        int count = service.publishExamResults("exam-1", "teacher@school.test");
        assertEquals(1, count);
        assertEquals("PUBLISHED", graded.getStatus());
        assertNotNull(graded.getPublishedAt());

        int retryCount = service.publishExamResults("exam-1", "teacher@school.test");
        assertEquals(0, retryCount);
    }

    private Exam activeExam() {
        Exam exam = new Exam();
        exam.setId("exam-1");
        exam.setClassId("GRADE-10-A");
        exam.setSubject("Mathematics");
        exam.setStatus("PUBLISHED");
        exam.setTotalMarks(10);
        exam.setStartTime(LocalDateTime.now().minusHours(1));
        exam.setEndTime(LocalDateTime.now().plusHours(1));
        return exam;
    }

    private Student student(String classId) {
        Student s = new Student();
        s.setId("stu-1");
        s.setStudentClass(classId);
        return s;
    }

    private Question question(String id, String type, String answer, int marks) {
        Question q = new Question();
        q.setId(id);
        q.setExamId("exam-1");
        q.setQuestionType(type);
        q.setCorrectAnswer(answer);
        q.setMarks(marks);
        return q;
    }
}
