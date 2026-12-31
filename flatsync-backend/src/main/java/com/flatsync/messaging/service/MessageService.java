package com.flatsync.messaging.service;

import com.flatsync.messaging.requestdtos.SendMessageRequestDTO;
import com.flatsync.messaging.responsedtos.MessageHistoryResponseDTO;
import com.flatsync.messaging.responsedtos.MessageReceiptResponseDTO;
import com.flatsync.messaging.responsedtos.MessageResponseDTO;

import java.util.UUID;

public interface MessageService {

    MessageResponseDTO sendMessage(UUID senderId, SendMessageRequestDTO request);

    MessageHistoryResponseDTO getHistory(
            UUID userId,
            UUID conversationId,
            Long beforeSequence,
            Long afterSequence,
            Integer limit
    );

    MessageReceiptResponseDTO markDelivered(UUID userId, UUID conversationId, long sequence);

    MessageReceiptResponseDTO markRead(UUID userId, UUID conversationId, long sequence);
}
