package com.sms.backend.security;

import java.util.List;

import org.springframework.stereotype.Service;

import com.sms.backend.exception.ApiException;
import com.sms.backend.model.School;
import com.sms.backend.model.SchoolMembership;
import com.sms.backend.repository.SchoolMembershipRepository;
import com.sms.backend.repository.SchoolRepository;

/**
 * Centralized server-side tenant membership and isolation enforcement.
 * Fails closed when tenant identity or membership cannot be verified.
 */
@Service
public class TenantAccessService {

    private final SchoolRepository schoolRepository;
    private final SchoolMembershipRepository membershipRepository;

    public TenantAccessService(
            SchoolRepository schoolRepository,
            SchoolMembershipRepository membershipRepository) {
        this.schoolRepository = schoolRepository;
        this.membershipRepository = membershipRepository;
    }

    public List<SchoolMembership> getActiveMemberships(String userId) {
        if (userId == null || userId.isBlank()) {
            throw ApiException.forbidden("Authenticated user identity is required.");
        }
        return membershipRepository.findByUserIdAndStatus(userId, "ACTIVE");
    }

    public SchoolMembership requireActiveMembership(String userId, String schoolId) {
        if (userId == null || userId.isBlank() || schoolId == null || schoolId.isBlank()) {
            throw ApiException.forbidden("Valid user and school tenant context are required.");
        }
        School school = schoolRepository.findById(schoolId)
                .orElseThrow(() -> ApiException.forbidden("Access denied for the requested school."));
        if (!"ACTIVE".equals(school.getStatus())) {
            throw ApiException.forbidden("This school tenant is currently inactive.");
        }
        SchoolMembership membership = membershipRepository.findByUserIdAndSchoolId(userId, schoolId)
                .orElseThrow(() -> ApiException.forbidden("You do not have membership in this school."));
        if (!"ACTIVE".equals(membership.getStatus())) {
            throw ApiException.forbidden("Your membership in this school is not active.");
        }
        return membership;
    }

    /**
     * Enforces that a persisted resource belongs to the active tenant.
     * Fails closed if either the active tenant or resource tenant is missing or mismatched.
     */
    public void requireTenantMatch(String activeSchoolId, String resourceSchoolId) {
        if (activeSchoolId == null || activeSchoolId.isBlank()
                || resourceSchoolId == null || resourceSchoolId.isBlank()
                || !activeSchoolId.equals(resourceSchoolId)) {
            throw ApiException.forbidden("Cross-tenant access is prohibited.");
        }
    }
}
