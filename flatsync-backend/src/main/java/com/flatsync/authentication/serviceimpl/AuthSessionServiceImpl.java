package com.flatsync.authentication.serviceimpl;

import com.flatsync.authentication.entity.AuthSession;
import com.flatsync.authentication.repository.AuthSessionRepository;
import com.flatsync.authentication.service.AuthSessionService;
import com.flatsync.exception.UnauthorizedException;
import com.flatsync.user.entity.User;
import com.flatsync.user.enums.AccountStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthSessionServiceImpl implements AuthSessionService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final int TOKEN_BYTE_LENGTH = 48;
    // Update lastSeenAt at most once per minute so rapid reloads don't contend on row locks
    private static final long LAST_SEEN_THROTTLE_SECONDS = 60L;

    private final AuthSessionRepository authSessionRepository;

    @Value("${app.security.jwt.refresh-token-expiration-days:7}")
    private long sessionExpirationDays;

    @Override
    @Transactional
    public IssuedSession createSession(User user) {
        String rawToken = generateOpaqueToken();
        long maxAgeSeconds = getSessionExpirationSeconds();
        Instant now = Instant.now();

        AuthSession session = AuthSession.builder()
                .user(user)
                .sessionTokenHash(RefreshTokenServiceImpl.sha256Hex(rawToken))
                .expiresAt(now.plusSeconds(maxAgeSeconds))
                .lastSeenAt(now)
                .build();
        authSessionRepository.save(session);

        return new IssuedSession(rawToken, maxAgeSeconds);
    }

    @Override
    @Transactional(noRollbackFor = UnauthorizedException.class)
    public User validateAndTouchSession(String rawSessionToken) {
        if (rawSessionToken == null || rawSessionToken.isBlank()) {
            throw new UnauthorizedException("SESSION_MISSING", "No active session found.");
        }

        Instant now = Instant.now();
        String tokenHash = RefreshTokenServiceImpl.sha256Hex(rawSessionToken);
        AuthSession session = authSessionRepository.findBySessionTokenHashWithUser(tokenHash)
                .orElseThrow(() -> new UnauthorizedException("SESSION_INVALID", "Invalid session."));

        if (session.isRevoked()) {
            throw new UnauthorizedException("SESSION_REVOKED", "Your session has ended. Please sign in again.");
        }

        if (session.isExpired(now)) {
            authSessionRepository.revokeByTokenHash(tokenHash, now);
            throw new UnauthorizedException("SESSION_EXPIRED", "Your session has expired. Please sign in again.");
        }

        User user = session.getUser();
        if (!user.isEmailVerified() || user.getAccountStatus() != AccountStatus.ACTIVE) {
            authSessionRepository.revokeByTokenHash(tokenHash, now);
            throw new UnauthorizedException("ACCOUNT_NOT_ACTIVE", "Your account is not active.");
        }

        // Non-blocking throttled touch avoids write lock contention during rapid reloads/multi-tab opens
        if (session.getLastSeenAt() == null
                || Duration.between(session.getLastSeenAt(), now).getSeconds() >= LAST_SEEN_THROTTLE_SECONDS) {
            authSessionRepository.touchLastSeen(session.getId(), now);
        }

        return user;
    }

    @Override
    @Transactional
    public void revokeByRawToken(String rawSessionToken) {
        if (rawSessionToken == null || rawSessionToken.isBlank()) {
            return;
        }
        String tokenHash = RefreshTokenServiceImpl.sha256Hex(rawSessionToken);
        authSessionRepository.revokeByTokenHash(tokenHash, Instant.now());
    }

    @Override
    @Transactional
    public void revokeAllForUser(User user) {
        authSessionRepository.revokeAllActiveByUserId(user.getId(), Instant.now());
    }

    @Override
    public long getSessionExpirationSeconds() {
        return Duration.ofDays(sessionExpirationDays).toSeconds();
    }

    private String generateOpaqueToken() {
        byte[] bytes = new byte[TOKEN_BYTE_LENGTH];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
