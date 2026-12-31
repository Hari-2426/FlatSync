package com.flatsync.messaging.responsedtos;

import com.flatsync.listing.enums.ListingStatus;
import com.flatsync.listing.enums.PricingBasis;
import com.flatsync.messaging.enums.ConversationType;
import com.flatsync.messaging.enums.EnquiryStatus;
import com.flatsync.messaging.enums.MessageStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConversationSummaryResponseDTO {
    private UUID id;
    private ConversationType conversationType;
    private EnquiryStatus enquiryStatus;
    private UUID enquiryInitiatorId;
    private boolean canSend;
    private String readOnlyReason; // null | BLOCKED | CONNECTION_REMOVED | ENQUIRY_WAITING | ENQUIRY_DECLINED | LISTING_UNAVAILABLE | ACCOUNT_UNAVAILABLE
    private boolean blocked;
    private boolean incomingPendingEnquiry;
    private boolean waitingForOwnerResponse;
    private long unreadCount;
    private Long myLastReadSequence;
    private Long peerLastReadSequence;
    private Long peerLastDeliveredSequence;

    private PeerParticipantDTO peer;
    private PropertyPreviewDTO property;

    private UUID lastMessageId;
    private Long lastMessageSequence;
    private String lastMessagePreview;
    private UUID lastMessageSenderId;
    private MessageStatus lastMessageStatus;
    private Instant lastMessageAt;
    private Instant updatedAt;

    @Getter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PeerParticipantDTO {
        private UUID userId;
        private UUID flatmateProfileId;
        private String displayName;
        private String avatarUrl;
        private boolean emailVerified;
        private boolean online;
    }

    @Getter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PropertyPreviewDTO {
        private UUID listingId;
        private String title;
        private String city;
        private String locality;
        private BigDecimal monthlyRent;
        private PricingBasis pricingBasis;
        private ListingStatus status;
        private boolean available;
        private String coverImageUrl;
        private UUID ownerId;
    }
}
