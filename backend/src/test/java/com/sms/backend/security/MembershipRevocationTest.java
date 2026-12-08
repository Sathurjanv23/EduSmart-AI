package com.sms.backend.security;

import com.sms.backend.exception.ApiException;
import com.sms.backend.model.School;
import com.sms.backend.model.SchoolMembership;
import com.sms.backend.repository.SchoolMembershipRepository;
import com.sms.backend.repository.SchoolRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MembershipRevocationTest {

    @Mock
    private SchoolRepository schoolRepository;

    @Mock
    private SchoolMembershipRepository membershipRepository;

    private TenantAccessService tenantAccessService;

    @BeforeEach
    void setUp() {
        tenantAccessService = new TenantAccessService(schoolRepository, membershipRepository);
    }

    @Test
    void revokedMembershipIsRejected() {
        School school = new School();
        school.setId("school-a");
        when(schoolRepository.findById("school-a")).thenReturn(Optional.of(school));

        SchoolMembership revoked = new SchoolMembership();
        revoked.setUserId("user-1");
        revoked.setSchoolId("school-a");
        revoked.setStatus("REVOKED");

        when(membershipRepository.findByUserIdAndSchoolId("user-1", "school-a"))
                .thenReturn(Optional.of(revoked));

        assertThrows(ApiException.class,
                () -> tenantAccessService.requireActiveMembership("user-1", "school-a"));
    }

    @Test
    void missingMembershipIsRejected() {
        School school = new School();
        school.setId("school-b");
        when(schoolRepository.findById("school-b")).thenReturn(Optional.of(school));

        when(membershipRepository.findByUserIdAndSchoolId("user-1", "school-b"))
                .thenReturn(Optional.empty());

        assertThrows(ApiException.class,
                () -> tenantAccessService.requireActiveMembership("user-1", "school-b"));
    }
}
