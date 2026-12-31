package com.flatsync.messaging.responsedtos;

import com.flatsync.messaging.enums.MessageStatus;
import com.flatsync.messaging.enums.MessageType;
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
public class MessageResponseDTO {
    private UUID id;
    private UUID conversationId;
    private UUID senderId;
    private String senderName;
    private UUID clientMessageId;
    private Long messageSequence;
    private MessageType messageType;
    private String content;
    private MessageStatus status;
    private boolean ownMessage;
    private Instant createdAt;
}
