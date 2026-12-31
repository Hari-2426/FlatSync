package com.flatsync.messaging.requestdtos;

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
public class TypingRequestDTO {

    @NotNull(message = "Conversation ID is required.")
    private UUID conversationId;
}
