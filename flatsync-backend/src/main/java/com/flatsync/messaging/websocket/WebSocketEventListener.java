package com.flatsync.messaging.websocket;

import com.flatsync.messaging.service.PresenceService;
import com.flatsync.messaging.service.TypingService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionConnectedEvent;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

import java.security.Principal;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class WebSocketEventListener {

    private final PresenceService presenceService;
    private final TypingService typingService;

    @EventListener
    public void onConnected(SessionConnectedEvent event) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
        Principal user = accessor.getUser();
        String sessionId = accessor.getSessionId();
        if (user != null && sessionId != null) {
            try {
                presenceService.registerSession(UUID.fromString(user.getName()), sessionId);
            } catch (IllegalArgumentException ignored) {
                // Ignore malformed principals
            }
        }
    }

    @EventListener
    public void onDisconnected(SessionDisconnectEvent event) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
        Principal user = accessor.getUser();
        String sessionId = accessor.getSessionId();
        if (user != null && sessionId != null) {
            try {
                UUID userId = UUID.fromString(user.getName());
                typingService.clearUser(userId);
                presenceService.unregisterSession(userId, sessionId);
            } catch (IllegalArgumentException ignored) {
                // Ignore malformed principals
            }
        }
    }
}
