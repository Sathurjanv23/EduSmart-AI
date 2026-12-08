package com.sms.backend.repository;

import com.sms.backend.model.Notification;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;
import java.util.Optional;

public interface NotificationRepository extends MongoRepository<Notification, String> {
    Optional<Notification> findByIdAndSchoolId(String id, String schoolId);
    List<Notification> findByUserIdOrderByCreatedAtDesc(String userId);
    List<Notification> findByUserIdAndSchoolIdOrderByCreatedAtDesc(String userId, String schoolId);
    List<Notification> findByUserIdIsNullOrderByCreatedAtDesc();
    List<Notification> findByUserIdIsNullAndSchoolIdOrderByCreatedAtDesc(String schoolId);
}
