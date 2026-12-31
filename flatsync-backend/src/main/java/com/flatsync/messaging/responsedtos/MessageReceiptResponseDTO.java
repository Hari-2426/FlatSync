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
public class MessageReceiptResponseDTO {
    private UUID conversationId;
    private UUID userId;
    private Long lastDeliveredMessageSequence;
    private Long lastReadMessageSequence;
    private Instant timestamp;
}
