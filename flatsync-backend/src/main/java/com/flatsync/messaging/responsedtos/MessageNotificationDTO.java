package com.flatsync.messaging.responsedtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MessageNotificationDTO {
    private UUID conversationId;
    private UUID messageId;
    private UUID senderId;
    private String senderName;
    private String conversationType;
    private String propertyTitle;
    private Instant timestamp;
}
