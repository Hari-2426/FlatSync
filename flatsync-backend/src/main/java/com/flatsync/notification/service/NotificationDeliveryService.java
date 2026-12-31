package com.flatsync.notification.service;

import com.flatsync.notification.responsedtos.NotificationResponseDTO;

import java.util.List;
import java.util.UUID;

public interface NotificationDeliveryService {

    void publishCreated(UUID recipientId, NotificationResponseDTO dto, long unreadCount);

    void publishUpdated(UUID recipientId, NotificationResponseDTO dto, long unreadCount);

    void publishRead(UUID recipientId, UUID notificationId, Long version, long unreadCount);

    void publishAllRead(UUID recipientId, List<UUID> notificationIds, long unreadCount);

    void publishDeleted(UUID recipientId, UUID notificationId, long unreadCount);

    void publishUnreadCount(UUID recipientId, long unreadCount);
}
