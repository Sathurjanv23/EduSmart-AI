package com.sms.backend.repository;

import com.sms.backend.model.StudentIntervention;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StudentInterventionRepository extends MongoRepository<StudentIntervention, String> {
    Optional<StudentIntervention> findByIdAndSchoolId(String id, String schoolId);
    List<StudentIntervention> findBySchoolIdOrderByCreatedAtDesc(String schoolId);
    List<StudentIntervention> findByStudentIdOrderByCreatedAtDesc(String studentId);
    List<StudentIntervention> findByStudentIdAndSchoolIdOrderByCreatedAtDesc(String studentId, String schoolId);
}
