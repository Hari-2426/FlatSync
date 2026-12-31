package com.flatsync.messaging.serviceimpl;

import com.flatsync.connection.entity.ConnectionRequest;
import com.flatsync.connection.enums.ConnectionStatus;
import com.flatsync.connection.repository.ConnectionRequestRepository;
import com.flatsync.listing.entity.FlatListing;
import com.flatsync.listing.enums.ListingStatus;
import com.flatsync.messaging.entity.Conversation;
import com.flatsync.messaging.enums.ConversationType;
import com.flatsync.messaging.enums.EnquiryStatus;
import com.flatsync.messaging.exception.ConversationNotFoundException;
import com.flatsync.messaging.exception.MessagingNotAllowedException;
import com.flatsync.messaging.repository.ConversationRepository;
import com.flatsync.messaging.repository.MessageRepository;
import com.flatsync.messaging.service.MessagingAuthorizationService;
import com.flatsync.moderation.repository.UserBlockRepository;
import com.flatsync.user.entity.User;
import com.flatsync.user.enums.AccountStatus;
import com.flatsync.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MessagingAuthorizationServiceImpl implements MessagingAuthorizationService {

    private final ConversationRepository conversationRepository;
    private final ConnectionRequestRepository connectionRequestRepository;
    private final UserBlockRepository userBlockRepository;
    private final UserRepository userRepository;
    private final MessageRepository messageRepository;

    @Override
    @Transactional(readOnly = true)
    public Conversation requireParticipant(UUID userId, UUID conversationId) {
        Conversation conversation = conversationRepository.findByIdWithDetails(conversationId)
                .orElseThrow(() -> new ConversationNotFoundException("Conversation not found."));
        if (!conversation.includesUser(userId)) {
            throw new ConversationNotFoundException("Conversation not found.");
        }
        return conversation;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isBlockedBetween(UUID userA, UUID userB) {
        return userBlockRepository.isBlockedEitherDirection(userA, userB);
    }

    @Override
    @Transactional(readOnly = true)
    public Eligibility checkMessagingEligibility(UUID senderId, Conversation conversation) {
        if (!conversation.includesUser(senderId)) {
            return new Eligibility(false, false, "NOT_PARTICIPANT");
        }
        UUID peerId = conversation.getOtherUserId(senderId);

        if (userBlockRepository.isBlockedEitherDirection(senderId, peerId)) {
            return new Eligibility(false, true, "BLOCKED");
        }

        User sender = userRepository.findById(senderId).orElse(null);
        User peer = userRepository.findById(peerId).orElse(null);
        if (sender == null || sender.getAccountStatus() != AccountStatus.ACTIVE || !sender.isEmailVerified()
                || peer == null || peer.getAccountStatus() != AccountStatus.ACTIVE || !peer.isEmailVerified()) {
            return new Eligibility(false, false, "ACCOUNT_UNAVAILABLE");
        }

        if (conversation.getConversationType() == ConversationType.FLATMATE) {
            UUID[] pair = ConnectionRequest.canonicalPair(senderId, peerId);
            boolean connected = connectionRequestRepository.findActiveForPair(pair[0], pair[1])
                    .map(cr -> cr.getStatus() == ConnectionStatus.ACCEPTED)
                    .orElse(false);
            if (!connected) {
                return new Eligibility(false, false, "CONNECTION_REMOVED");
            }
            return new Eligibility(true, false, null);
        }

        // PROPERTY_ENQUIRY rules
        FlatListing listing = conversation.getListing();
        if (listing == null || listing.getStatus() == ListingStatus.REMOVED) {
            return new Eligibility(false, false, "LISTING_UNAVAILABLE");
        }
        EnquiryStatus status = conversation.getEnquiryStatus();
        if (status == EnquiryStatus.DECLINED || status == EnquiryStatus.CLOSED) {
            return new Eligibility(false, false, "ENQUIRY_DECLINED");
        }
        if (status == EnquiryStatus.PENDING) {
            boolean isInitiator = conversation.getEnquiryInitiator() != null
                    && conversation.getEnquiryInitiator().getId().equals(senderId);
            if (isInitiator) {
                long sentByInitiator = messageRepository.countByConversationIdAndSenderId(conversation.getId(), senderId);
                if (sentByInitiator >= 1) {
                    return new Eligibility(false, false, "ENQUIRY_WAITING");
                }
            }
            // Listing owner replying directly auto-accepts the enquiry
            return new Eligibility(true, false, null);
        }
        return new Eligibility(true, false, null);
    }

    @Override
    @Transactional(readOnly = true)
    public void assertCanSend(UUID senderId, Conversation conversation) {
        Eligibility el = checkMessagingEligibility(senderId, conversation);
        if (!el.canSend()) {
            String msg = switch (el.readOnlyReason() != null ? el.readOnlyReason() : "") {
                case "BLOCKED" -> "Messaging is unavailable for this conversation.";
                case "CONNECTION_REMOVED" -> "You can view previous messages, but messaging is unavailable until you reconnect.";
                case "ENQUIRY_WAITING" -> "Waiting for the property owner's response before sending another message.";
                case "ENQUIRY_DECLINED" -> "This property enquiry has been declined.";
                case "LISTING_UNAVAILABLE" -> "This listing is no longer available for new messages.";
                case "ACCOUNT_UNAVAILABLE" -> "This account is currently unavailable for messaging.";
                default -> "You are not allowed to send messages in this conversation.";
            };
            throw new MessagingNotAllowedException(el.readOnlyReason() != null ? el.readOnlyReason() : "NOT_ALLOWED", msg);
        }
    }
}
