package com.flatsync.messaging.controller;

import com.flatsync.exception.BadRequestException;
import com.flatsync.exception.ForbiddenException;
import com.flatsync.exception.ResourceNotFoundException;
import com.flatsync.exception.UnauthorizedException;
import com.flatsync.messaging.constants.MessagingConstants;
import com.flatsync.messaging.requestdtos.MarkMessageDeliveredRequestDTO;
import com.flatsync.messaging.requestdtos.MarkMessageReadRequestDTO;
import com.flatsync.messaging.requestdtos.SendMessageRequestDTO;
import com.flatsync.messaging.requestdtos.TypingRequestDTO;
import com.flatsync.messaging.responsedtos.MessageErrorResponseDTO;
import com.flatsync.messaging.service.MessageService;
import com.flatsync.messaging.service.TypingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import java.security.Principal;
import java.time.Instant;
import java.util.UUID;

@Slf4j
@Controller
@RequiredArgsConstructor
public class MessageWebSocketController {

    private final MessageService messageService;
    private final TypingService typingService;
    private final SimpMessagingTemplate messagingTemplate;

    @MessageMapping("/chat.send")
    public void send(@Payload SendMessageRequestDTO request, Principal principal) {
        UUID senderId = requireUserId(principal);
        try {
            messageService.sendMessage(senderId, request);
        } catch (BadRequestException ex) {
            sendError(senderId, ex.getCode(), ex.getMessage(), request.getConversationId(), request.getClientMessageId());
        } catch (ForbiddenException ex) {
            sendError(senderId, ex.getCode(), ex.getMessage(), request.getConversationId(), request.getClientMessageId());
        } catch (ResourceNotFoundException ex) {
            sendError(senderId, ex.getCode(), ex.getMessage(), request.getConversationId(), request.getClientMessageId());
        } catch (UnauthorizedException ex) {
            sendError(senderId, ex.getCode(), ex.getMessage(), request.getConversationId(), request.getClientMessageId());
        } catch (Exception ex) {
            log.warn("WebSocket send error for userId={}: {}", senderId, ex.getMessage());
            sendError(senderId, "SEND_FAILED", "Unable to send message right now.",
                    request.getConversationId(), request.getClientMessageId());
        }
    }

    @MessageMapping("/chat.read")
    public void read(@Payload MarkMessageReadRequestDTO request, Principal principal) {
        UUID userId = requireUserId(principal);
        try {
            messageService.markRead(userId, request.getConversationId(), request.getMessageSequence());
        } catch (ResourceNotFoundException ex) {
            sendError(userId, ex.getCode(), ex.getMessage(), request.getConversationId(), null);
        } catch (Exception ex) {
            sendError(userId, "READ_FAILED", "Unable to update read status.", request.getConversationId(), null);
        }
    }

    @MessageMapping("/chat.delivered")
    public void delivered(@Payload MarkMessageDeliveredRequestDTO request, Principal principal) {
        UUID userId = requireUserId(principal);
        try {
            messageService.markDelivered(userId, request.getConversationId(), request.getMessageSequence());
        } catch (ResourceNotFoundException ex) {
            sendError(userId, ex.getCode(), ex.getMessage(), request.getConversationId(), null);
        } catch (Exception ex) {
            sendError(userId, "DELIVERY_FAILED", "Unable to update delivery status.", request.getConversationId(), null);
        }
    }

    @MessageMapping("/chat.typing")
    public void typing(@Payload TypingRequestDTO request, Principal principal) {
        UUID userId = requireUserId(principal);
        typingService.startTyping(userId, request.getConversationId());
    }

    @MessageMapping("/chat.stop-typing")
    public void stopTyping(@Payload TypingRequestDTO request, Principal principal) {
        UUID userId = requireUserId(principal);
        typingService.stopTyping(userId, request.getConversationId());
    }

    private UUID requireUserId(Principal principal) {
        if (principal == null || principal.getName() == null) {
            throw new IllegalStateException("Unauthenticated STOMP message");
        }
        return UUID.fromString(principal.getName());
    }

    private void sendError(UUID userId, String code, String message, UUID conversationId, UUID clientMessageId) {
        messagingTemplate.convertAndSendToUser(
                userId.toString(),
                MessagingConstants.DEST_ERRORS,
                MessageErrorResponseDTO.builder()
                        .code(code)
                        .message(message)
                        .conversationId(conversationId)
                        .clientMessageId(clientMessageId)
                        .timestamp(Instant.now())
                        .build()
        );
    }
}
