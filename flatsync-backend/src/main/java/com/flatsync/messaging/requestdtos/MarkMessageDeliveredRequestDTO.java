package com.flatsync.messaging.requestdtos;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MarkMessageDeliveredRequestDTO {

    @NotNull(message = "Conversation ID is required.")
    private UUID conversationId;

    @NotNull(message = "Message sequence is required.")
    @Min(value = 1, message = "Message sequence must be positive.")
    private Long messageSequence;
}
