package com.sms.backend.repository;

import com.sms.backend.model.ReportCard;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ReportCardRepository extends MongoRepository<ReportCard, String> {
    Optional<ReportCard> findByIdAndSchoolId(String id, String schoolId);

    List<ReportCard> findByStudentId(String studentId);

    List<ReportCard> findByStudentIdAndSchoolId(String studentId, String schoolId);

    List<ReportCard> findByClassId(String classId);

    List<ReportCard> findByClassIdAndSchoolId(String classId, String schoolId);

    ReportCard findByStudentIdAndAcademicYearAndSemester(String studentId, String year, Integer semester);
}
