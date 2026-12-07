package com.sms.backend.repository;

import com.sms.backend.model.Exam;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ExamRepository extends MongoRepository<Exam, String> {
    Optional<Exam> findByIdAndSchoolId(String id, String schoolId);

    List<Exam> findBySchoolId(String schoolId);

    List<Exam> findByClassId(String classId);

    List<Exam> findByClassIdAndSchoolId(String classId, String schoolId);

    List<Exam> findByClassIdAndStatus(String classId, String status);

    List<Exam> findBySubject(String subject);

    List<Exam> findByStatus(String status);
}
