package com.flatsync.messaging.service;

import com.flatsync.messaging.responsedtos.ConversationSummaryResponseDTO;

import java.util.UUID;

public interface PropertyEnquiryService {

    ConversationSummaryResponseDTO acceptEnquiry(UUID ownerId, UUID conversationId);

    ConversationSummaryResponseDTO declineEnquiry(UUID ownerId, UUID conversationId);
}
