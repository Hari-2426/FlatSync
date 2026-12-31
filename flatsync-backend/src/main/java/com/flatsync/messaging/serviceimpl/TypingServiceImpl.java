package com.flatsync.messaging.serviceimpl;

import com.flatsync.messaging.constants.MessagingConstants;
import com.flatsync.messaging.entity.Conversation;
import com.flatsync.messaging.responsedtos.TypingResponseDTO;
import com.flatsync.messaging.service.MessagingAuthorizationService;
import com.flatsync.messaging.service.TypingService;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class TypingServiceImpl implements TypingService {

    private static final long MIN_INTERVAL_MS = 1000L;

    private final MessagingAuthorizationService authService;
    private final SimpMessagingTemplate messagingTemplate;
    private final Map<String, Long> lastStartSent = new ConcurrentHashMap<>();

    @Override
    public void startTyping(UUID senderId, UUID conversationId) {
        if (senderId == null || conversationId == null) return;
        String key = senderId + ":" + conversationId;
        long now = System.currentTimeMillis();
        Long prev = lastStartSent.get(key);
        if (prev != null && (now - prev) < MIN_INTERVAL_MS) {
            return;
        }
        Conversation conv;
        try {
            conv = authService.requireParticipant(senderId, conversationId);
        } catch (Exception e) {
            return;
        }
        MessagingAuthorizationService.Eligibility el = authService.checkMessagingEligibility(senderId, conv);
        if (!el.canSend() || el.blocked()) {
            return;
        }
        lastStartSent.put(key, now);
        UUID peerId = conv.getOtherUserId(senderId);
        messagingTemplate.convertAndSendToUser(
                peerId.toString(),
                MessagingConstants.DEST_TYPING,
                TypingResponseDTO.builder()
                        .conversationId(conversationId)
                        .userId(senderId)
                        .typing(true)
                        .timestamp(Instant.now())
                        .build()
        );
    }

    @Override
    public void stopTyping(UUID senderId, UUID conversationId) {
        if (senderId == null || conversationId == null) return;
        lastStartSent.remove(senderId + ":" + conversationId);
        Conversation conv;
        try {
            conv = authService.requireParticipant(senderId, conversationId);
        } catch (Exception e) {
            return;
        }
        UUID peerId = conv.getOtherUserId(senderId);
        if (authService.isBlockedBetween(senderId, peerId)) {
            return;
        }
        messagingTemplate.convertAndSendToUser(
                peerId.toString(),
                MessagingConstants.DEST_TYPING,
                TypingResponseDTO.builder()
                        .conversationId(conversationId)
                        .userId(senderId)
                        .typing(false)
                        .timestamp(Instant.now())
                        .build()
        );
    }

    @Override
    public void clearUser(UUID userId) {
        if (userId == null) return;
        String prefix = userId + ":";
        lastStartSent.keySet().removeIf(k -> k.startsWith(prefix));
    }
}
