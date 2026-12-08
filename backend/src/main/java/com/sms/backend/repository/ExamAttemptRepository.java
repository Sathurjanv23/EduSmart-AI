package com.sms.backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.sms.backend.model.ExamAttempt;

public interface ExamAttemptRepository extends MongoRepository<ExamAttempt, String> {
    Optional<ExamAttempt> findByIdAndSchoolId(String id, String schoolId);
    List<ExamAttempt> findByExamIdOrderBySubmittedAtDesc(String examId);
    List<ExamAttempt> findByStudentIdOrderByStartedAtDesc(String studentId);
    List<ExamAttempt> findByStudentIdAndStatusOrderByPublishedAtDesc(String studentId, String status);
    Optional<ExamAttempt> findByExamIdAndStudentIdAndAttemptNumber(String examId, String studentId, int attemptNumber);
}
