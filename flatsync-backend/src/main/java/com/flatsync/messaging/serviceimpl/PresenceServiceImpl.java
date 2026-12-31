package com.flatsync.messaging.serviceimpl;

import com.flatsync.messaging.constants.MessagingConstants;
import com.flatsync.messaging.repository.ConversationRepository;
import com.flatsync.messaging.responsedtos.PresenceResponseDTO;
import com.flatsync.messaging.service.PresenceService;
import com.flatsync.moderation.repository.UserBlockRepository;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class PresenceServiceImpl implements PresenceService {

    private final SimpMessagingTemplate messagingTemplate;
    private final ConversationRepository conversationRepository;
    private final UserBlockRepository userBlockRepository;

    private final Map<UUID, Set<String>> userSessions = new ConcurrentHashMap<>();
    private final Map<UUID, ScheduledFuture<?>> pendingOfflineTasks = new ConcurrentHashMap<>();
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "flatsync-presence-grace");
        t.setDaemon(true);
        return t;
    });

    @Override
    public void registerSession(UUID userId, String sessionId) {
        if (userId == null || sessionId == null) return;
        ScheduledFuture<?> grace = pendingOfflineTasks.remove(userId);
        if (grace != null) {
            grace.cancel(false);
        }
        Set<String> sessions = userSessions.computeIfAbsent(userId, k -> ConcurrentHashMap.newKeySet());
        boolean wasOffline = sessions.isEmpty();
        sessions.add(sessionId);
        if (wasOffline) {
            notifyPeerPresenceChange(userId, true);
        }
    }

    @Override
    public void unregisterSession(UUID userId, String sessionId) {
        if (userId == null || sessionId == null) return;
        Set<String> sessions = userSessions.get(userId);
        if (sessions == null) return;
        sessions.remove(sessionId);
        if (sessions.isEmpty()) {
            // Short grace period prevents flicker during browser refresh / quick reconnect
            ScheduledFuture<?> existing = pendingOfflineTasks.remove(userId);
            if (existing != null) existing.cancel(false);

            ScheduledFuture<?> task = scheduler.schedule(() -> {
                Set<String> current = userSessions.get(userId);
                if (current == null || current.isEmpty()) {
                    userSessions.remove(userId);
                    pendingOfflineTasks.remove(userId);
                    notifyPeerPresenceChange(userId, false);
                }
            }, MessagingConstants.PRESENCE_OFFLINE_GRACE_MS, TimeUnit.MILLISECONDS);
            pendingOfflineTasks.put(userId, task);
        }
    }

    @Override
    public void disconnectAllForUser(UUID userId) {
        if (userId == null) return;
        ScheduledFuture<?> grace = pendingOfflineTasks.remove(userId);
        if (grace != null) grace.cancel(false);
        Set<String> removed = userSessions.remove(userId);
        if (removed != null && !removed.isEmpty()) {
            notifyPeerPresenceChange(userId, false);
        }
    }

    @Override
    public boolean isOnline(UUID userId) {
        if (userId == null) return false;
        Set<String> sessions = userSessions.get(userId);
        return sessions != null && !sessions.isEmpty();
    }

    @Override
    public void notifyPeerPresenceChange(UUID userId, boolean online) {
        try {
            List<UUID> peers = conversationRepository.findPeerUserIds(userId);
            if (peers.isEmpty()) return;
            Set<UUID> blocked = userBlockRepository.findAllBlockedPeerIds(userId);
            PresenceResponseDTO payload = PresenceResponseDTO.builder()
                    .userId(userId)
                    .online(online)
                    .timestamp(Instant.now())
                    .build();
            for (UUID peerId : peers) {
                if (blocked.contains(peerId)) continue;
                messagingTemplate.convertAndSendToUser(
                        peerId.toString(),
                        MessagingConstants.DEST_PRESENCE,
                        payload
                );
            }
        } catch (Exception ex) {
            log.debug("Could not broadcast presence update for userId={}: {}", userId, ex.getMessage());
        }
    }

    @PreDestroy
    void shutdown() {
        scheduler.shutdownNow();
    }
}
