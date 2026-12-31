package com.flatsync.notification.event;

import com.flatsync.notification.enums.NotificationCategory;
import com.flatsync.notification.enums.NotificationPriority;
import com.flatsync.notification.enums.NotificationType;
import lombok.Builder;
import lombok.Getter;

import java.util.Map;
import java.util.UUID;

/**
 * Internal domain event published when a business action warrants a user notification.
 * Decouples feature services (connections, messaging, listings) from persistence & STOMP delivery.
 */
@Getter
@Builder
public class NotificationEvent {

    private final UUID recipientId;
    private final UUID actorId;
    private final NotificationType type;
    private final NotificationCategory category;
    @Builder.Default
    private final NotificationPriority priority = NotificationPriority.NORMAL;
    private final String title;
    private final String message;
    private final String referenceType;
    private final UUID referenceId;
    private final Map<String, Object> metadata;
    private final String deduplicationKey;
    private final String groupKey;
    @Builder.Default
    private final boolean groupable = false;
    @Builder.Default
    private final boolean mandatory = false;
}
