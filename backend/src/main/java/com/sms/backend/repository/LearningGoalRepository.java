package com.sms.backend.repository;

import com.sms.backend.model.LearningGoal;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface LearningGoalRepository extends MongoRepository<LearningGoal, String> {
    Optional<LearningGoal> findByIdAndSchoolId(String id, String schoolId);
    List<LearningGoal> findByStudentIdOrderByCreatedAtDesc(String studentId);
    List<LearningGoal> findByStudentIdAndSchoolIdOrderByCreatedAtDesc(String studentId, String schoolId);
    List<LearningGoal> findBySchoolId(String schoolId);
}
