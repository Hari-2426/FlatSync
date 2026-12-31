package com.flatsync.messaging.service;

import com.flatsync.messaging.entity.Conversation;

import java.util.UUID;

public interface MessagingAuthorizationService {

    Eligibility checkMessagingEligibility(UUID senderId, Conversation conversation);

    boolean isBlockedBetween(UUID userA, UUID userB);

    Conversation requireParticipant(UUID userId, UUID conversationId);

    void assertCanSend(UUID senderId, Conversation conversation);

    record Eligibility(boolean canSend, boolean blocked, String readOnlyReason) {
    }
}
