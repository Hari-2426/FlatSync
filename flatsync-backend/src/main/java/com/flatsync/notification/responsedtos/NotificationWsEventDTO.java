package com.flatsync.notification.responsedtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationWsEventDTO {

    private String eventType;
    private NotificationResponseDTO notification;
    private UUID notificationId;
    private List<UUID> notificationIds;
    private Long version;
    private long unreadCount;
    private Instant timestamp;
}
