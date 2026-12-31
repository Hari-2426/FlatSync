package com.flatsync.messaging.service;

import java.util.UUID;

public interface TypingService {

    void startTyping(UUID senderId, UUID conversationId);

    void stopTyping(UUID senderId, UUID conversationId);

    void clearUser(UUID userId);
}
