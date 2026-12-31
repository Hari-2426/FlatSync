package com.flatsync.messaging.mapper;

import com.flatsync.messaging.entity.Message;
import com.flatsync.messaging.enums.MessageStatus;
import com.flatsync.messaging.responsedtos.MessageResponseDTO;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class MessageMapper {

    public MessageResponseDTO toDTO(
            Message message,
            UUID viewerId,
            long peerLastDeliveredSeq,
            long peerLastReadSeq
    ) {
        boolean own = message.getSender().getId().equals(viewerId);
        MessageStatus status = resolveStatus(message.getMessageSequence(), own, peerLastDeliveredSeq, peerLastReadSeq);
        return MessageResponseDTO.builder()
                .id(message.getId())
                .conversationId(message.getConversation().getId())
                .senderId(message.getSender().getId())
                .senderName(message.getSender().getFullName())
                .clientMessageId(message.getClientMessageId())
                .messageSequence(message.getMessageSequence())
                .messageType(message.getMessageType())
                .content(message.getContent())
                .status(status)
                .ownMessage(own)
                .createdAt(message.getCreatedAt())
                .build();
    }

    public MessageStatus resolveStatus(
            long sequence,
            boolean ownMessage,
            long peerLastDeliveredSeq,
            long peerLastReadSeq
    ) {
        if (!ownMessage) {
            return MessageStatus.DELIVERED;
        }
        if (peerLastReadSeq >= sequence) {
            return MessageStatus.READ;
        }
        if (peerLastDeliveredSeq >= sequence) {
            return MessageStatus.DELIVERED;
        }
        return MessageStatus.SENT;
    }

    public String toPreviewText(String content) {
        if (content == null || content.isBlank()) return "";
        String flat = content.replace('\n', ' ').trim();
        return flat.length() > 80 ? flat.substring(0, 77) + "..." : flat;
    }
}
