package com.sms.backend.repository;

import com.sms.backend.model.StudyActivity;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StudyActivityRepository extends MongoRepository<StudyActivity, String> {
    Optional<StudyActivity> findByIdAndSchoolId(String id, String schoolId);
    List<StudyActivity> findByStudentIdOrderByScheduledDateAsc(String studentId);
    List<StudyActivity> findByStudentIdAndSchoolIdOrderByScheduledDateAsc(String studentId, String schoolId);
    List<StudyActivity> findByPlanIdAndSchoolIdOrderByScheduledDateAsc(String planId, String schoolId);
    List<StudyActivity> findBySchoolId(String schoolId);
}
