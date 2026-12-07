package com.sms.backend.repository;

import com.sms.backend.model.Timetable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TimetableRepository extends MongoRepository<Timetable, String> {
    Optional<Timetable> findByIdAndSchoolId(String id, String schoolId);

    List<Timetable> findBySchoolId(String schoolId);

    List<Timetable> findByClassId(String classId);

    List<Timetable> findByClassIdAndSchoolId(String classId, String schoolId);

    List<Timetable> findByDay(String day);

    Timetable findByClassIdAndDay(String classId, String day);

    List<Timetable> findByClassIdAndAcademicYear(String classId, String academicYear);

    List<Timetable> findByStatus(String status);
}
