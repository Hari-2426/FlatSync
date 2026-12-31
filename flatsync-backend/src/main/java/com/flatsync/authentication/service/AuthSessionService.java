package com.flatsync.authentication.service;

import com.flatsync.user.entity.User;

public interface AuthSessionService {

    IssuedSession createSession(User user);

    User validateAndTouchSession(String rawSessionToken);

    void revokeByRawToken(String rawSessionToken);

    void revokeAllForUser(User user);

    long getSessionExpirationSeconds();

    record IssuedSession(String rawToken, long maxAgeSeconds) {
    }
}
