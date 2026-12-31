package com.flatsync.messaging.service;

import java.util.UUID;

public interface PresenceService {

    void registerSession(UUID userId, String sessionId);

    void unregisterSession(UUID userId, String sessionId);

    void disconnectAllForUser(UUID userId);

    boolean isOnline(UUID userId);

    void notifyPeerPresenceChange(UUID userId, boolean online);
}
