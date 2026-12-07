package com.sms.backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.sms.backend.model.SchoolMembership;

public interface SchoolMembershipRepository extends MongoRepository<SchoolMembership, String> {
    List<SchoolMembership> findByUserIdAndStatus(String userId, String status);
    Optional<SchoolMembership> findByUserIdAndSchoolId(String userId, String schoolId);
    List<SchoolMembership> findBySchoolId(String schoolId);
}
