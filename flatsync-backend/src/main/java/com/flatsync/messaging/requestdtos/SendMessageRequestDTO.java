package com.flatsync.messaging.requestdtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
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
public class SendMessageRequestDTO {

    @NotNull(message = "Conversation ID is required.")
    private UUID conversationId;

    @NotNull(message = "Client message ID is required.")
    private UUID clientMessageId;

    @NotBlank(message = "Message content cannot be empty.")
    @Size(max = 4000, message = "Message cannot exceed 4000 characters.")
    private String content;
}
