package com.sms.backend.repository;

import com.sms.backend.model.Question;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface QuestionRepository extends MongoRepository<Question, String> {
    Optional<Question> findByIdAndSchoolId(String id, String schoolId);
    List<Question> findByExamId(String examId);
    List<Question> findByExamIdAndSchoolId(String examId, String schoolId);
}
