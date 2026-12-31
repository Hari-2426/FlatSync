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
public class MessageErrorResponseDTO {
    private String code;
    private String message;
    private UUID conversationId;
    private UUID clientMessageId;
    private Instant timestamp;
}
