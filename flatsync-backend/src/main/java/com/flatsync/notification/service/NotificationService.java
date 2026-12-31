package com.flatsync.notification.service;

import com.flatsync.notification.enums.NotificationType;
import com.flatsync.notification.event.NotificationEvent;
import com.flatsync.notification.responsedtos.NotificationCountResponseDTO;
import com.flatsync.notification.responsedtos.NotificationPageResponseDTO;
import com.flatsync.notification.responsedtos.NotificationResponseDTO;
import com.flatsync.notification.requestdtos.NotificationFilterRequestDTO;

import java.util.List;
import java.util.UUID;

public interface NotificationService {

    NotificationPageResponseDTO getNotifications(UUID userId, NotificationFilterRequestDTO filter);

    NotificationCountResponseDTO getUnreadCount(UUID userId);

    NotificationResponseDTO markAsRead(UUID userId, UUID notificationId);

    int markAllAsRead(UUID userId);

    void deleteNotification(UUID userId, UUID notificationId);

    int clearReadNotifications(UUID userId);

    void markReadByReference(UUID recipientId, String referenceType, UUID referenceId, List<NotificationType> types);

    void processEvent(NotificationEvent event);
}
