package com.sms.backend.repository;

import com.sms.backend.model.Attendance;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface AttendanceRepository extends MongoRepository<Attendance, String> {
    List<Attendance> findBySchoolId(String schoolId);

    List<Attendance> findByStudentId(String studentId);

    List<Attendance> findByStudentIdAndSchoolId(String studentId, String schoolId);

    List<Attendance> findByClassIdAndAttendanceDate(String classId, LocalDate attendanceDate);

    List<Attendance> findByClassIdAndAttendanceDateAndSchoolId(String classId, LocalDate attendanceDate, String schoolId);

    Optional<Attendance> findByStudentIdAndClassIdAndAttendanceDate(String studentId, String classId,
            LocalDate attendanceDate);
}