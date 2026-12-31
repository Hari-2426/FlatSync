package com.flatsync.authentication.serviceimpl;

import com.flatsync.authentication.entity.RefreshToken;
import com.flatsync.authentication.repository.RefreshTokenRepository;
import com.flatsync.authentication.service.AuthSessionService;
import com.flatsync.authentication.service.RefreshTokenService;
import com.flatsync.exception.UnauthorizedException;
import com.flatsync.user.entity.User;
import com.flatsync.user.enums.AccountStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;

@Slf4j
@Service
@RequiredArgsConstructor
public class RefreshTokenServiceImpl implements RefreshTokenService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final int TOKEN_BYTE_LENGTH = 48;

    private final RefreshTokenRepository refreshTokenRepository;
    private final AuthSessionService authSessionService;

    @Value("${app.security.jwt.refresh-token-expiration-days:7}")
    private long refreshExpirationDays;

    @Override
    @Transactional
    public IssuedRefreshToken createRefreshToken(User user) {
        String rawToken = generateOpaqueToken();
        long maxAgeSeconds = getRefreshExpirationSeconds();
        Instant expiresAt = Instant.now().plusSeconds(maxAgeSeconds);

        RefreshToken entity = RefreshToken.builder()
                .user(user)
                .tokenHash(sha256Hex(rawToken))
                .expiresAt(expiresAt)
                .build();
        refreshTokenRepository.save(entity);

        return new IssuedRefreshToken(rawToken, maxAgeSeconds);
    }

    @Override
    @Transactional(noRollbackFor = UnauthorizedException.class)
    public RotatedRefreshToken rotateRefreshToken(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw new UnauthorizedException("REFRESH_TOKEN_MISSING", "Refresh token is missing.");
        }

        Instant now = Instant.now();
        String tokenHash = sha256Hex(rawRefreshToken);
        RefreshToken existing = refreshTokenRepository.findByTokenHashForUpdate(tokenHash)
                .orElseThrow(() -> new UnauthorizedException("INVALID_REFRESH_TOKEN", "Invalid refresh token."));

        // Reuse detection: if a previously revoked refresh token is presented again,
        // revoke every active session belonging to that user immediately.
        if (existing.isRevoked()) {
            log.warn("Refresh token reuse detected for userId={} — revoking all active sessions and refresh tokens",
                    existing.getUser().getId());
            refreshTokenRepository.revokeAllActiveByUserId(existing.getUser().getId(), now);
            authSessionService.revokeAllForUser(existing.getUser());
            throw new UnauthorizedException("REFRESH_TOKEN_REUSED",
                    "Your session has been revoked for security. Please sign in again.");
        }

        if (existing.isExpired(now)) {
            existing.setRevokedAt(now);
            refreshTokenRepository.save(existing);
            throw new UnauthorizedException("REFRESH_TOKEN_EXPIRED",
                    "Your session has expired. Please sign in again.");
        }

        User user = existing.getUser();
        if (!user.isEmailVerified() || user.getAccountStatus() != AccountStatus.ACTIVE) {
            existing.setRevokedAt(now);
            refreshTokenRepository.save(existing);
            throw new UnauthorizedException("ACCOUNT_NOT_ACTIVE",
                    "Your account is not active. Please contact support.");
        }

        // Revoke old token and issue rotated replacement
        existing.setRevokedAt(now);
        refreshTokenRepository.save(existing);

        IssuedRefreshToken next = createRefreshToken(user);
        return new RotatedRefreshToken(user, next.rawToken(), next.maxAgeSeconds());
    }

    @Override
    @Transactional
    public void revokeByRawToken(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            return;
        }
        String tokenHash = sha256Hex(rawRefreshToken);
        refreshTokenRepository.findByTokenHashForUpdate(tokenHash).ifPresent(token -> {
            if (!token.isRevoked()) {
                token.setRevokedAt(Instant.now());
                refreshTokenRepository.save(token);
            }
        });
    }

    @Override
    @Transactional
    public void revokeAllForUser(User user) {
        refreshTokenRepository.revokeAllActiveByUserId(user.getId(), Instant.now());
    }

    @Override
    public long getRefreshExpirationSeconds() {
        return Duration.ofDays(refreshExpirationDays).toSeconds();
    }

    private String generateOpaqueToken() {
        byte[] bytes = new byte[TOKEN_BYTE_LENGTH];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public static String sha256Hex(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashed);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to compute SHA-256 hash", ex);
        }
    }
}
