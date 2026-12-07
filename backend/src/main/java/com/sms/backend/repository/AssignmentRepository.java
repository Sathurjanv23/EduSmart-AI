package com.sms.backend.repository;

import com.sms.backend.model.Assignment;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AssignmentRepository extends MongoRepository<Assignment, String> {
    Optional<Assignment> findByIdAndSchoolId(String id, String schoolId);

    List<Assignment> findBySchoolId(String schoolId);

    List<Assignment> findByClassId(String classId);

    List<Assignment> findByClassIdAndSchoolId(String classId, String schoolId);

    List<Assignment> findByClassIdAndStatus(String classId, String status);

    List<Assignment> findByClassIdInAndStatus(List<String> classIds, String status);

    List<Assignment> findBySubject(String subject);

    List<Assignment> findByStatus(String status);

    List<Assignment> findByCreatedBy(String createdBy);

    List<Assignment> findByFileUrlOrAttachmentUrl(String fileUrl, String attachmentUrl);

    List<Assignment> findByFileUrlContainingOrAttachmentUrlContaining(String fileUrl, String attachmentUrl);
}
