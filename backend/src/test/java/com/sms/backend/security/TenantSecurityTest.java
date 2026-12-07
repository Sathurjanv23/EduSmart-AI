package com.sms.backend.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.sms.backend.exception.ApiException;
import com.sms.backend.model.School;
import com.sms.backend.model.SchoolMembership;
import com.sms.backend.repository.SchoolMembershipRepository;
import com.sms.backend.repository.SchoolRepository;

@ExtendWith(MockitoExtension.class)
class TenantSecurityTest {

    @Mock
    private SchoolRepository schoolRepository;

    @Mock
    private SchoolMembershipRepository membershipRepository;

    @InjectMocks
    private TenantAccessService tenantAccessService;

    @AfterEach
    void cleanup() {
        TenantContext.clear();
    }

    @Test
    void activeMembershipSucceedsForActiveSchool() {
        School schoolA = school("school-A", "ACTIVE");
        SchoolMembership mem = membership("user-1", "school-A", "TEACHER", "ACTIVE");

        when(schoolRepository.findById("school-A")).thenReturn(Optional.of(schoolA));
        when(membershipRepository.findByUserIdAndSchoolId("user-1", "school-A")).thenReturn(Optional.of(mem));

        SchoolMembership resolved = tenantAccessService.requireActiveMembership("user-1", "school-A");
        assertEquals("TEACHER", resolved.getRole());
    }

    @Test
    void revokedMembershipIsDenied() {
        School schoolA = school("school-A", "ACTIVE");
        SchoolMembership revoked = membership("user-1", "school-A", "TEACHER", "REVOKED");

        when(schoolRepository.findById("school-A")).thenReturn(Optional.of(schoolA));
        when(membershipRepository.findByUserIdAndSchoolId("user-1", "school-A")).thenReturn(Optional.of(revoked));

        assertThrows(ApiException.class,
                () -> tenantAccessService.requireActiveMembership("user-1", "school-A"));
    }

    @Test
    void crossTenantResourceAccessIsRejected() {
        assertThrows(ApiException.class,
                () -> tenantAccessService.requireTenantMatch("school-A", "school-B"));
        assertThrows(ApiException.class,
                () -> tenantAccessService.requireTenantMatch("school-A", null));
        assertThrows(ApiException.class,
                () -> tenantAccessService.requireTenantMatch(null, "school-A"));
    }

    @Test
    void tenantContextClearsCleanly() {
        TenantContext.setSchoolId("school-A");
        assertEquals("school-A", TenantContext.getSchoolId());
        TenantContext.clear();
        assertNull(TenantContext.getSchoolId());
    }

    private School school(String id, String status) {
        School s = new School();
        s.setId(id);
        s.setStatus(status);
        return s;
    }

    private SchoolMembership membership(String userId, String schoolId, String role, String status) {
        SchoolMembership m = new SchoolMembership();
        m.setUserId(userId);
        m.setSchoolId(schoolId);
        m.setRole(role);
        m.setStatus(status);
        return m;
    }
}
