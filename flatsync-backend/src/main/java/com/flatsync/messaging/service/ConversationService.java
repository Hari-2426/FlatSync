package com.flatsync.messaging.service;

import com.flatsync.messaging.responsedtos.ConversationSummaryResponseDTO;
import com.flatsync.messaging.responsedtos.UnreadCountResponseDTO;

import java.util.List;
import java.util.UUID;

public interface ConversationService {

    List<ConversationSummaryResponseDTO> listConversations(UUID userId, String filter, String search);

    ConversationSummaryResponseDTO getConversationSummary(UUID userId, UUID conversationId);

    ConversationSummaryResponseDTO openOrCreateFlatmateConversation(UUID userId, UUID flatmateProfileId);

    ConversationSummaryResponseDTO openOrCreatePropertyEnquiry(UUID userId, UUID listingId);

    UnreadCountResponseDTO getUnreadCounts(UUID userId);

    void publishConversationUpdates(UUID conversationId);
}
