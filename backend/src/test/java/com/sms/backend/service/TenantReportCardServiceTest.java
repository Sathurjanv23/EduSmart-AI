package com.sms.backend.service;

import com.sms.backend.exception.ApiException;
import com.sms.backend.model.ReportCard;
import com.sms.backend.repository.ReportCardRepository;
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
class TenantReportCardServiceTest {

    @Mock
    private ReportCardRepository reportCardRepository;

    private ReportCardService reportCardService;

    @BeforeEach
    void setUp() {
        reportCardService = new ReportCardService(reportCardRepository);
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void getReportCardByIdBlocksCrossTenantAccess() {
        TenantContext.setSchoolId("school-a");
        when(reportCardRepository.findByIdAndSchoolId("rc-b", "school-a")).thenReturn(Optional.empty());

        assertThrows(ApiException.class, () -> reportCardService.getReportCardById("rc-b"));
        verify(reportCardRepository).findByIdAndSchoolId("rc-b", "school-a");
        verify(reportCardRepository, never()).findById("rc-b");
    }

    @Test
    void getClassReportCardsScopesToActiveTenant() {
        TenantContext.setSchoolId("school-a");
        ReportCard rc = new ReportCard();
        rc.setId("rc-1");
        rc.setSchoolId("school-a");
        when(reportCardRepository.findByClassIdAndSchoolId("10-A", "school-a")).thenReturn(List.of(rc));

        List<ReportCard> result = reportCardService.getClassReportCards("10-A");

        assertEquals(1, result.size());
        verify(reportCardRepository).findByClassIdAndSchoolId("10-A", "school-a");
    }
}
