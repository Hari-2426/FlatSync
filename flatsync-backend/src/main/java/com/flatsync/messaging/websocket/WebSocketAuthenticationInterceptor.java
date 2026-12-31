package com.flatsync.messaging.websocket;

import com.flatsync.user.entity.User;
import com.flatsync.user.enums.AccountStatus;
import com.flatsync.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Component;

import java.security.Principal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Authenticates STOMP CONNECT via in-memory Bearer JWT header and strictly enforces:
 * - No JWT in URL query params
 * - Authenticated Principal required for every SUBSCRIBE / SEND
 * - Only approved /user/queue/* subscriptions and /app/chat.* send destinations allowed
 * - Rejects expired tokens on active connections
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WebSocketAuthenticationInterceptor implements ChannelInterceptor {

    private static final Set<String> ALLOWED_SUBSCRIBE_DESTINATIONS = Set.of(
            "/user/queue/messages",
            "/user/queue/message-ack",
            "/user/queue/receipts",
            "/user/queue/typing",
            "/user/queue/presence",
            "/user/queue/conversations",
            "/user/queue/notifications",
            "/user/queue/notification-updates",
            "/user/queue/errors"
    );

    private static final Set<String> ALLOWED_SEND_DESTINATIONS = Set.of(
            "/app/chat.send",
            "/app/chat.read",
            "/app/chat.delivered",
            "/app/chat.typing",
            "/app/chat.stop-typing"
    );

    private static final String ATTR_JWT_EXP = "flatsync_jwt_exp";

    private final JwtDecoder jwtDecoder;
    private final UserRepository userRepository;

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null || accessor.getCommand() == null) {
            return message;
        }

        StompCommand command = accessor.getCommand();

        if (StompCommand.CONNECT.equals(command)) {
            authenticateConnect(accessor);
            return message;
        }

        if (StompCommand.SUBSCRIBE.equals(command)) {
            Principal user = requireAuthenticatedAndUnexpired(accessor);
            String dest = accessor.getDestination();
            if (dest == null || !ALLOWED_SUBSCRIBE_DESTINATIONS.contains(dest)) {
                log.warn("Rejected unauthorized STOMP SUBSCRIBE destination={} user={}", dest, user.getName());
                throw new MessageDeliveryException("UNAUTHORIZED_SUBSCRIPTION");
            }
            return message;
        }

        if (StompCommand.SEND.equals(command)) {
            Principal user = requireAuthenticatedAndUnexpired(accessor);
            String dest = accessor.getDestination();
            if (dest == null || !ALLOWED_SEND_DESTINATIONS.contains(dest)) {
                log.warn("Rejected unauthorized STOMP SEND destination={} user={}", dest, user.getName());
                throw new MessageDeliveryException("UNAUTHORIZED_DESTINATION");
            }
            return message;
        }

        return message;
    }

    private void authenticateConnect(StompHeaderAccessor accessor) {
        String authHeader = accessor.getFirstNativeHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new MessageDeliveryException("UNAUTHENTICATED");
        }
        String token = authHeader.substring(7).trim();
        if (token.isEmpty()) {
            throw new MessageDeliveryException("UNAUTHENTICATED");
        }

        Jwt jwt;
        try {
            jwt = jwtDecoder.decode(token);
        } catch (JwtException ex) {
            throw new MessageDeliveryException("INVALID_OR_EXPIRED_TOKEN");
        }

        UUID userId;
        try {
            userId = UUID.fromString(jwt.getSubject());
        } catch (Exception ex) {
            throw new MessageDeliveryException("INVALID_TOKEN_SUBJECT");
        }

        User user = userRepository.findById(userId).orElse(null);
        if (user == null || user.getAccountStatus() != AccountStatus.ACTIVE || !user.isEmailVerified()) {
            throw new MessageDeliveryException("ACCOUNT_UNAVAILABLE");
        }

        String role = jwt.getClaimAsString("role");
        List<SimpleGrantedAuthority> authorities = (role != null && !role.isBlank())
                ? List.of(new SimpleGrantedAuthority("ROLE_" + role))
                : List.of();

        UsernamePasswordAuthenticationToken principal =
                new UsernamePasswordAuthenticationToken(userId.toString(), null, authorities);
        accessor.setUser(principal);

        Map<String, Object> attrs = accessor.getSessionAttributes();
        if (attrs != null && jwt.getExpiresAt() != null) {
            attrs.put(ATTR_JWT_EXP, jwt.getExpiresAt());
        }
    }

    private Principal requireAuthenticatedAndUnexpired(StompHeaderAccessor accessor) {
        Principal user = accessor.getUser();
        if (user == null || user.getName() == null || user.getName().isBlank()) {
            throw new MessageDeliveryException("UNAUTHENTICATED");
        }
        Map<String, Object> attrs = accessor.getSessionAttributes();
        if (attrs != null && attrs.get(ATTR_JWT_EXP) instanceof Instant exp) {
            if (Instant.now().isAfter(exp)) {
                throw new MessageDeliveryException("TOKEN_EXPIRED");
            }
        }
        return user;
    }
}
