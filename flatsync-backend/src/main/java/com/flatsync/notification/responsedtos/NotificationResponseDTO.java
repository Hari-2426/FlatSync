package com.flatsync.notification.responsedtos;

import com.flatsync.notification.enums.NotificationCategory;
import com.flatsync.notification.enums.NotificationPriority;
import com.flatsync.notification.enums.NotificationType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationResponseDTO {

    private UUID id;
    private UUID actorId;
    private String actorName;
    private String actorAvatarUrl;
    private NotificationType type;
    private NotificationCategory category;
    private NotificationPriority priority;
    private String title;
    private String message;
    private String referenceType;
    private UUID referenceId;
    private Map<String, Object> metadata;
    private Integer groupCount;
    private boolean read;
    private Instant readAt;
    private Long version;
    private Instant createdAt;
    private Instant updatedAt;
}
