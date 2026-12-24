package com.sms.backend.repository;

import com.sms.backend.model.LearningPlan;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface LearningPlanRepository extends MongoRepository<LearningPlan, String> {
    Optional<LearningPlan> findByIdAndSchoolId(String id, String schoolId);
    List<LearningPlan> findByStudentIdOrderByGeneratedAtDesc(String studentId);
    List<LearningPlan> findByStudentIdAndSchoolIdOrderByGeneratedAtDesc(String studentId, String schoolId);
    List<LearningPlan> findBySchoolId(String schoolId);
}
