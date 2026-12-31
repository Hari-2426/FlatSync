package com.flatsync.messaging.controller;

import com.flatsync.common.responsedtos.ApiResponseDTO;
import com.flatsync.messaging.requestdtos.MarkMessageDeliveredRequestDTO;
import com.flatsync.messaging.requestdtos.MarkMessageReadRequestDTO;
import com.flatsync.messaging.requestdtos.SendMessageRequestDTO;
import com.flatsync.messaging.responsedtos.MessageHistoryResponseDTO;
import com.flatsync.messaging.responsedtos.MessageReceiptResponseDTO;
import com.flatsync.messaging.responsedtos.MessageResponseDTO;
import com.flatsync.messaging.service.MessageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/conversations/{conversationId}")
@RequiredArgsConstructor
@Tag(name = "Messages", description = "Persistent message history, fallback sending, and monotonic delivery/read receipts")
@SecurityRequirement(name = "bearerAuth")
public class MessageController {

    private final MessageService messageService;

    @GetMapping("/messages")
    @Operation(summary = "Cursor-paginated message history (default 30 messages)")
    public ResponseEntity<ApiResponseDTO<MessageHistoryResponseDTO>> history(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID conversationId,
            @RequestParam(required = false) Long beforeSequence,
            @RequestParam(required = false) Long afterSequence,
            @RequestParam(defaultValue = "30") Integer limit
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Messages fetched",
                messageService.getHistory(userId, conversationId, beforeSequence, afterSequence, limit)));
    }

    @PostMapping("/messages")
    @Operation(summary = "REST fallback for sending an idempotent message (same rules as STOMP)")
    public ResponseEntity<ApiResponseDTO<MessageResponseDTO>> send(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID conversationId,
            @Valid @RequestBody SendMessageRequestDTO request
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        request.setConversationId(conversationId);
        return ResponseEntity.ok(ApiResponseDTO.ok("Message sent", messageService.sendMessage(userId, request)));
    }

    @PatchMapping("/delivered")
    @Operation(summary = "Monotonically advance delivered message sequence")
    public ResponseEntity<ApiResponseDTO<MessageReceiptResponseDTO>> markDelivered(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID conversationId,
            @Valid @RequestBody MarkMessageDeliveredRequestDTO request
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Delivery updated",
                messageService.markDelivered(userId, conversationId, request.getMessageSequence())));
    }

    @PatchMapping("/read")
    @Operation(summary = "Monotonically advance read message sequence")
    public ResponseEntity<ApiResponseDTO<MessageReceiptResponseDTO>> markRead(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID conversationId,
            @Valid @RequestBody MarkMessageReadRequestDTO request
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Read position updated",
                messageService.markRead(userId, conversationId, request.getMessageSequence())));
    }
}
