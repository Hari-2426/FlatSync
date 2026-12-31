package com.flatsync.authentication.service;

import com.flatsync.user.entity.User;

public interface RefreshTokenService {

    IssuedRefreshToken createRefreshToken(User user);

    RotatedRefreshToken rotateRefreshToken(String rawRefreshToken);

    void revokeByRawToken(String rawRefreshToken);

    void revokeAllForUser(User user);

    long getRefreshExpirationSeconds();

    record IssuedRefreshToken(String rawToken, long maxAgeSeconds) {
    }

    record RotatedRefreshToken(User user, String rawToken, long maxAgeSeconds) {
    }
}
