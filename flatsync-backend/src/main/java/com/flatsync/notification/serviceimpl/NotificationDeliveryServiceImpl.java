package com.flatsync.notification.serviceimpl;

import com.flatsync.notification.constants.NotificationConstants;
import com.flatsync.notification.responsedtos.NotificationResponseDTO;
import com.flatsync.notification.responsedtos.NotificationWsEventDTO;
import com.flatsync.notification.service.NotificationDeliveryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationDeliveryServiceImpl implements NotificationDeliveryService {

    private final SimpMessagingTemplate messagingTemplate;

    @Override
    public void publishCreated(UUID recipientId, NotificationResponseDTO dto, long unreadCount) {
        send(recipientId, NotificationWsEventDTO.builder()
                .eventType(NotificationConstants.WS_CREATED)
                .notification(dto)
                .notificationId(dto.getId())
                .version(dto.getVersion())
                .unreadCount(unreadCount)
                .timestamp(Instant.now())
                .build());
    }

    @Override
    public void publishUpdated(UUID recipientId, NotificationResponseDTO dto, long unreadCount) {
        send(recipientId, NotificationWsEventDTO.builder()
                .eventType(NotificationConstants.WS_UPDATED)
                .notification(dto)
                .notificationId(dto.getId())
                .version(dto.getVersion())
                .unreadCount(unreadCount)
                .timestamp(Instant.now())
                .build());
    }

    @Override
    public void publishRead(UUID recipientId, UUID notificationId, Long version, long unreadCount) {
        send(recipientId, NotificationWsEventDTO.builder()
                .eventType(NotificationConstants.WS_READ)
                .notificationId(notificationId)
                .version(version)
                .unreadCount(unreadCount)
                .timestamp(Instant.now())
                .build());
    }

    @Override
    public void publishAllRead(UUID recipientId, List<UUID> notificationIds, long unreadCount) {
        send(recipientId, NotificationWsEventDTO.builder()
                .eventType(NotificationConstants.WS_ALL_READ)
                .notificationIds(notificationIds)
                .unreadCount(unreadCount)
                .timestamp(Instant.now())
                .build());
    }

    @Override
    public void publishDeleted(UUID recipientId, UUID notificationId, long unreadCount) {
        send(recipientId, NotificationWsEventDTO.builder()
                .eventType(NotificationConstants.WS_DELETED)
                .notificationId(notificationId)
                .unreadCount(unreadCount)
                .timestamp(Instant.now())
                .build());
    }

    @Override
    public void publishUnreadCount(UUID recipientId, long unreadCount) {
        send(recipientId, NotificationWsEventDTO.builder()
                .eventType(NotificationConstants.WS_UNREAD_COUNT)
                .unreadCount(unreadCount)
                .timestamp(Instant.now())
                .build());
    }

    private void send(UUID recipientId, NotificationWsEventDTO payload) {
        try {
            messagingTemplate.convertAndSendToUser(
                    recipientId.toString(),
                    NotificationConstants.DEST_NOTIFICATION_UPDATES,
                    payload
            );
        } catch (Exception ex) {
            // Delivery errors must never break committed business operations
            log.warn("Failed to deliver notification WS event type={} recipientId={}", payload.getEventType(), recipientId);
        }
    }
}
