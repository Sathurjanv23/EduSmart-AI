package com.sms.backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import com.sms.backend.model.Student;

public interface StudentRepository extends MongoRepository<Student, String> {
    Optional<Student> findByEmail(String email);
    Optional<Student> findByEmailAndSchoolId(String email, String schoolId);
    Optional<Student> findByIdAndSchoolId(String id, String schoolId);
    List<Student> findBySchoolId(String schoolId);
    Page<Student> findBySchoolId(String schoolId, Pageable pageable);
    List<Student> findByParentEmail(String parentEmail);
    List<Student> findByParentEmailAndSchoolId(String parentEmail, String schoolId);
    List<Student> findByStudentClass(String studentClass);
    List<Student> findByStudentClassAndSchoolId(String studentClass, String schoolId);
    Page<Student> findByNameContainingIgnoreCaseOrEmailContainingIgnoreCase(
            String name, String email, Pageable pageable);
    Page<Student> findBySchoolIdAndNameContainingIgnoreCaseOrSchoolIdAndEmailContainingIgnoreCase(
            String schoolId1, String name, String schoolId2, String email, Pageable pageable);
}
