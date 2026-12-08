package com.sms.backend.service;

import com.sms.backend.exception.ApiException;
import com.sms.backend.model.Notification;
import com.sms.backend.repository.NotificationRepository;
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
class TenantNotificationServiceTest {

    @Mock
    private NotificationRepository notificationRepository;

    private NotificationService notificationService;

    @BeforeEach
    void setUp() {
        notificationService = new NotificationService(notificationRepository);
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void requireByIdBlocksCrossTenantNotification() {
        TenantContext.setSchoolId("school-a");
        when(notificationRepository.findByIdAndSchoolId("notif-b", "school-a")).thenReturn(Optional.empty());

        assertThrows(ApiException.class, () -> notificationService.requireById("notif-b"));
        verify(notificationRepository).findByIdAndSchoolId("notif-b", "school-a");
        verify(notificationRepository, never()).findById("notif-b");
    }

    @Test
    void getNotificationsForUserScopesToActiveTenant() {
        TenantContext.setSchoolId("school-a");
        Notification n = new Notification("Title", "Body", "info", "user-1");
        n.setSchoolId("school-a");
        when(notificationRepository.findByUserIdAndSchoolIdOrderByCreatedAtDesc("user-1", "school-a"))
                .thenReturn(List.of(n));
        when(notificationRepository.findByUserIdIsNullAndSchoolIdOrderByCreatedAtDesc("school-a"))
                .thenReturn(List.of());

        List<Notification> result = notificationService.getNotificationsForUser("user-1");

        assertEquals(1, result.size());
        verify(notificationRepository).findByUserIdAndSchoolIdOrderByCreatedAtDesc("user-1", "school-a");
    }
}
