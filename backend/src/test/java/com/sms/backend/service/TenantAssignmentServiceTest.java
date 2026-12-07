package com.sms.backend.service;

import com.sms.backend.exception.ApiException;
import com.sms.backend.model.Assignment;
import com.sms.backend.repository.AssignmentRepository;
import com.sms.backend.repository.TeacherProfileRepository;
import com.sms.backend.security.AcademicAccessService;
import com.sms.backend.security.TenantContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TenantAssignmentServiceTest {

    @Mock private AssignmentRepository assignmentRepository;
    @Mock private TeacherProfileRepository teacherProfileRepository;
    @Mock private AcademicAccessService accessService;

    private AssignmentService assignmentService;

    @BeforeEach
    void setUp() {
        assignmentService = new AssignmentService(assignmentRepository, teacherProfileRepository, accessService);
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void requireByIdBlocksCrossTenantAssignment() {
        TenantContext.setSchoolId("school-a");
        when(assignmentRepository.findByIdAndSchoolId("assign-b", "school-a")).thenReturn(Optional.empty());

        assertThrows(ApiException.class, () -> assignmentService.requireById("assign-b"));
        verify(assignmentRepository).findByIdAndSchoolId("assign-b", "school-a");
        verify(assignmentRepository, never()).findById("assign-b");
    }

    @Test
    void getAssignmentsByClassScopesToActiveTenant() {
        TenantContext.setSchoolId("school-a");
        Assignment a = new Assignment();
        a.setId("assign-1");
        a.setSchoolId("school-a");
        when(assignmentRepository.findByClassIdAndSchoolId("10-A", "school-a")).thenReturn(List.of(a));

        List<Assignment> result = assignmentService.getAssignmentsByClass("10-A");

        assertEquals(1, result.size());
        verify(assignmentRepository).findByClassIdAndSchoolId("10-A", "school-a");
    }
}
