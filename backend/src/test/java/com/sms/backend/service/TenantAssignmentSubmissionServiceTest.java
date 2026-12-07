package com.sms.backend.service;

import com.sms.backend.exception.ApiException;
import com.sms.backend.repository.AssignmentSubmissionRepository;
import com.sms.backend.security.TenantContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TenantAssignmentSubmissionServiceTest {

    @Mock private AssignmentSubmissionRepository submissionRepository;
    @Mock private AssignmentService assignmentService;

    private AssignmentSubmissionService submissionService;

    @BeforeEach
    void setUp() {
        submissionService = new AssignmentSubmissionService(submissionRepository, assignmentService);
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void requireByIdBlocksCrossTenantSubmissionAccess() {
        TenantContext.setSchoolId("school-a");
        when(submissionRepository.findByIdAndSchoolId("sub-b", "school-a")).thenReturn(Optional.empty());

        assertThrows(ApiException.class, () -> submissionService.requireById("sub-b"));
        verify(submissionRepository).findByIdAndSchoolId("sub-b", "school-a");
        verify(submissionRepository, never()).findById("sub-b");
    }
}
