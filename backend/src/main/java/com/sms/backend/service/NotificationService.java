package com.sms.backend.service;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.springframework.stereotype.Service;

import com.sms.backend.exception.ApiException;
import com.sms.backend.model.Notification;
import com.sms.backend.repository.NotificationRepository;
import com.sms.backend.security.TenantContext;

@Service
public class NotificationService {
    private final NotificationRepository notificationRepository;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    public Notification createNotification(Notification notification) {
        notification.setSchoolId(TenantContext.getSchoolId());
        return notificationRepository.save(notification);
    }

    public List<Notification> getNotificationsForUser(String userId) {
        String schoolId = TenantContext.getSchoolId();
        List<Notification> userList = schoolId != null
                ? notificationRepository.findByUserIdAndSchoolIdOrderByCreatedAtDesc(userId, schoolId)
                : notificationRepository.findByUserIdOrderByCreatedAtDesc(userId);
        List<Notification> globalList = schoolId != null
                ? notificationRepository.findByUserIdIsNullAndSchoolIdOrderByCreatedAtDesc(schoolId)
                : notificationRepository.findByUserIdIsNullOrderByCreatedAtDesc();
        List<Notification> notifications = Stream.concat(userList.stream(), globalList.stream())
                .sorted((first, second) -> second.getCreatedAt().compareTo(first.getCreatedAt()))
                .toList();
        notifications.stream()
                .filter(notification -> notification.getUserId() == null)
                .forEach(notification -> notification.setRead(notification.isReadBy(userId)));
        return notifications;
    }

    public Notification requireById(String id) {
        String schoolId = TenantContext.getSchoolId();
        if (schoolId != null) {
            return notificationRepository.findByIdAndSchoolId(id, schoolId)
                    .orElseThrow(() -> ApiException.notFound("Notification"));
        }
        return notificationRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Notification"));
    }

    public void markAsRead(Notification notification, String readerId) {
        if (notification.getUserId() == null) {
            notification.markReadBy(readerId);
            notification.setRead(true);
        } else {
            notification.setRead(true);
        }
        notificationRepository.save(notification);
    }

    public void markAllAsRead(String userId) {
        List<Notification> notifications = new ArrayList<>(
                notificationRepository.findByUserIdOrderByCreatedAtDesc(userId));
        notifications.forEach(notification -> notification.setRead(true));
        List<Notification> globalNotifications = notificationRepository.findByUserIdIsNullOrderByCreatedAtDesc();
        globalNotifications.forEach(notification -> notification.markReadBy(userId));
        notifications.addAll(globalNotifications);
        notificationRepository.saveAll(notifications);
    }
}
