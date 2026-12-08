package com.sms.backend.service;

import com.sms.backend.exception.ApiException;
import com.sms.backend.model.StudentIntervention;
import com.sms.backend.repository.StudentInterventionRepository;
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
class StudentInterventionServiceTest {

    @Mock private StudentInterventionRepository interventionRepository;
    @Mock private StudentService studentService;

    private StudentInterventionService interventionService;

    @BeforeEach
    void setUp() {
        interventionService = new StudentInterventionService(interventionRepository, studentService);
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void requireByIdBlocksCrossTenantInterventionAccess() {
        TenantContext.setSchoolId("school-a");
        when(interventionRepository.findByIdAndSchoolId("int-b", "school-a")).thenReturn(Optional.empty());

        assertThrows(ApiException.class, () -> interventionService.requireById("int-b"));
        verify(interventionRepository).findByIdAndSchoolId("int-b", "school-a");
        verify(interventionRepository, never()).findById("int-b");
    }

    @Test
    void getInterventionsForStudentRedactsPrivateNotesWhenRequested() {
        TenantContext.setSchoolId("school-a");
        StudentIntervention item = new StudentIntervention();
        item.setId("int-1");
        item.setSchoolId("school-a");
        item.setStudentId("stu-1");
        item.setTitle("Math Support");
        item.setPrivateNotes("Confidential teacher observation");

        when(interventionRepository.findByStudentIdAndSchoolIdOrderByCreatedAtDesc("stu-1", "school-a"))
                .thenReturn(List.of(item));

        List<StudentIntervention> redacted = interventionService.getInterventionsForStudent("stu-1", false);
        assertEquals(1, redacted.size());
        assertNull(redacted.get(0).getPrivateNotes());

        List<StudentIntervention> full = interventionService.getInterventionsForStudent("stu-1", true);
        assertEquals("Confidential teacher observation", full.get(0).getPrivateNotes());
    }
}
