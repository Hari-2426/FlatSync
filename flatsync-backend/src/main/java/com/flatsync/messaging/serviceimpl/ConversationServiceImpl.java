package com.flatsync.messaging.serviceimpl;

import com.flatsync.connection.entity.ConnectionRequest;
import com.flatsync.connection.enums.ConnectionStatus;
import com.flatsync.connection.repository.ConnectionRequestRepository;
import com.flatsync.exception.BadRequestException;
import com.flatsync.exception.ResourceNotFoundException;
import com.flatsync.flatmate.entity.FlatmateDiscoveryProfile;
import com.flatsync.flatmate.repository.FlatmateDiscoveryProfileRepository;
import com.flatsync.listing.entity.FlatListing;
import com.flatsync.listing.entity.FlatListingRevision;
import com.flatsync.listing.entity.ListingRevisionImage;
import com.flatsync.listing.enums.ListingStatus;
import com.flatsync.listing.repository.ListingRepository;
import com.flatsync.listing.repository.ListingRevisionImageRepository;
import com.flatsync.listing.repository.ListingRevisionRepository;
import com.flatsync.messaging.constants.MessagingConstants;
import com.flatsync.messaging.entity.Conversation;
import com.flatsync.messaging.entity.ConversationParticipant;
import com.flatsync.messaging.entity.Message;
import com.flatsync.messaging.enums.ConversationType;
import com.flatsync.messaging.enums.EnquiryStatus;
import com.flatsync.messaging.enums.MessageStatus;
import com.flatsync.messaging.exception.MessagingNotAllowedException;
import com.flatsync.messaging.mapper.MessageMapper;
import com.flatsync.messaging.repository.ConversationParticipantRepository;
import com.flatsync.messaging.repository.ConversationRepository;
import com.flatsync.messaging.repository.MessageRepository;
import com.flatsync.messaging.responsedtos.ConversationSummaryResponseDTO;
import com.flatsync.messaging.responsedtos.UnreadCountResponseDTO;
import com.flatsync.messaging.service.ConversationService;
import com.flatsync.messaging.service.MessagingAuthorizationService;
import com.flatsync.messaging.service.PresenceService;
import com.flatsync.profile.entity.UserProfile;
import com.flatsync.profile.repository.UserProfileRepository;
import com.flatsync.user.entity.User;
import com.flatsync.user.enums.AccountStatus;
import com.flatsync.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ConversationServiceImpl implements ConversationService {

    private final ConversationRepository conversationRepository;
    private final ConversationParticipantRepository participantRepository;
    private final MessageRepository messageRepository;
    private final MessagingAuthorizationService authService;
    private final PresenceService presenceService;
    private final MessageMapper messageMapper;
    private final SimpMessagingTemplate messagingTemplate;

    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;
    private final FlatmateDiscoveryProfileRepository discoveryProfileRepository;
    private final ConnectionRequestRepository connectionRequestRepository;
    private final ListingRepository listingRepository;
    private final ListingRevisionRepository revisionRepository;
    private final ListingRevisionImageRepository revisionImageRepository;

    @Override
    @Transactional(readOnly = true)
    public List<ConversationSummaryResponseDTO> listConversations(UUID userId, String filter, String search) {
        List<Conversation> conversations = conversationRepository.findAllForUser(userId);
        if (conversations.isEmpty()) {
            return List.of();
        }
        List<ConversationSummaryResponseDTO> summaries = buildSummariesBatch(userId, conversations);

        String normFilter = filter != null ? filter.trim().toUpperCase() : "ALL";
        String normSearch = search != null ? search.trim().toLowerCase() : "";

        Set<UUID> contentMatches = new HashSet<>();
        if (!normSearch.isEmpty()) {
            List<UUID> ids = conversations.stream().map(Conversation::getId).toList();
            contentMatches.addAll(messageRepository.findConversationIdsMatchingContent(ids, normSearch));
        }

        return summaries.stream()
                .filter(s -> switch (normFilter) {
                    case "UNREAD" -> s.getUnreadCount() > 0;
                    case "FLATMATE", "FLATMATES" -> s.getConversationType() == ConversationType.FLATMATE;
                    case "ENQUIRY", "ENQUIRIES", "PROPERTY_ENQUIRY" -> s.getConversationType() == ConversationType.PROPERTY_ENQUIRY;
                    default -> true;
                })
                .filter(s -> {
                    if (normSearch.isEmpty()) return true;
                    boolean nameMatch = s.getPeer() != null && s.getPeer().getDisplayName() != null
                            && s.getPeer().getDisplayName().toLowerCase().contains(normSearch);
                    boolean propMatch = s.getProperty() != null && (
                            (s.getProperty().getTitle() != null && s.getProperty().getTitle().toLowerCase().contains(normSearch))
                            || (s.getProperty().getLocality() != null && s.getProperty().getLocality().toLowerCase().contains(normSearch))
                    );
                    boolean previewMatch = s.getLastMessagePreview() != null
                            && s.getLastMessagePreview().toLowerCase().contains(normSearch);
                    return nameMatch || propMatch || previewMatch || contentMatches.contains(s.getId());
                })
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ConversationSummaryResponseDTO getConversationSummary(UUID userId, UUID conversationId) {
        Conversation conv = authService.requireParticipant(userId, conversationId);
        return buildSummariesBatch(userId, List.of(conv)).get(0);
    }

    @Override
    @Transactional
    public ConversationSummaryResponseDTO openOrCreateFlatmateConversation(UUID userId, UUID flatmateProfileId) {
        FlatmateDiscoveryProfile targetFdp = discoveryProfileRepository.findByIdWithUser(flatmateProfileId)
                .orElseThrow(() -> new ResourceNotFoundException("PROFILE_NOT_FOUND", "Flatmate profile not found."));
        UUID peerId = targetFdp.getUser().getId();
        if (userId.equals(peerId)) {
            throw new BadRequestException("CANNOT_MESSAGE_SELF", "You cannot message yourself.");
        }

        UUID[] pair = ConnectionRequest.canonicalPair(userId, peerId);
        User lowUser = userRepository.findByIdForUpdate(pair[0])
                .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "User account not found."));
        User highUser = userRepository.findByIdForUpdate(pair[1])
                .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "User account not found."));

        if (authService.isBlockedBetween(userId, peerId)) {
            throw new MessagingNotAllowedException("BLOCKED", "Messaging is unavailable for this user.");
        }

        boolean connected = connectionRequestRepository.findActiveForPair(pair[0], pair[1])
                .map(cr -> cr.getStatus() == ConnectionStatus.ACCEPTED)
                .orElse(false);

        Conversation existing = conversationRepository
                .findFlatmateConversation(ConversationType.FLATMATE, pair[0], pair[1])
                .orElse(null);

        if (existing != null) {
            return buildSummariesBatch(userId, List.of(existing)).get(0);
        }

        if (!connected) {
            throw new MessagingNotAllowedException(
                    "CONNECTION_REQUIRED",
                    "You can message a flatmate only after your connection request is accepted."
            );
        }

        Conversation created = Conversation.builder()
                .conversationType(ConversationType.FLATMATE)
                .userLowId(pair[0])
                .userHighId(pair[1])
                .nextMessageSequence(1L)
                .build();
        created = conversationRepository.saveAndFlush(created);
        createParticipants(created, lowUser, highUser);
        return buildSummariesBatch(userId, List.of(created)).get(0);
    }

    @Override
    @Transactional
    public ConversationSummaryResponseDTO openOrCreatePropertyEnquiry(UUID userId, UUID listingId) {
        FlatListing listing = listingRepository.findByIdWithOwner(listingId)
                .orElseThrow(() -> new ResourceNotFoundException("LISTING_NOT_FOUND", "Property listing not found."));
        UUID ownerId = listing.getOwner().getId();
        if (userId.equals(ownerId)) {
            throw new BadRequestException("CANNOT_ENQUIRE_OWN_LISTING", "You cannot send an enquiry on your own listing.");
        }

        UUID[] pair = Conversation.canonicalPair(userId, ownerId);
        User lowUser = userRepository.findByIdForUpdate(pair[0])
                .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "User account not found."));
        User highUser = userRepository.findByIdForUpdate(pair[1])
                .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "User account not found."));
        User seeker = userId.equals(pair[0]) ? lowUser : highUser;

        if (authService.isBlockedBetween(userId, ownerId)) {
            throw new MessagingNotAllowedException("BLOCKED", "Messaging is unavailable for this listing owner.");
        }

        Conversation existing = conversationRepository
                .findPropertyEnquiry(ConversationType.PROPERTY_ENQUIRY, listingId, pair[0], pair[1])
                .orElse(null);

        if (existing != null) {
            return buildSummariesBatch(userId, List.of(existing)).get(0);
        }

        if (listing.getStatus() != ListingStatus.ACTIVE || listing.getPublishedRevisionId() == null) {
            throw new MessagingNotAllowedException(
                    "LISTING_UNAVAILABLE",
                    "This property is currently unavailable for new enquiries."
            );
        }
        User owner = ownerId.equals(pair[0]) ? lowUser : highUser;
        if (owner.getAccountStatus() != AccountStatus.ACTIVE || !owner.isEmailVerified()) {
            throw new MessagingNotAllowedException("ACCOUNT_UNAVAILABLE", "The listing owner is currently unavailable.");
        }

        Conversation created = Conversation.builder()
                .conversationType(ConversationType.PROPERTY_ENQUIRY)
                .userLowId(pair[0])
                .userHighId(pair[1])
                .listing(listing)
                .enquiryInitiator(seeker)
                .enquiryStatus(EnquiryStatus.PENDING)
                .nextMessageSequence(1L)
                .build();
        created = conversationRepository.saveAndFlush(created);
        createParticipants(created, lowUser, highUser);
        return buildSummariesBatch(userId, List.of(created)).get(0);
    }

    @Override
    @Transactional(readOnly = true)
    public UnreadCountResponseDTO getUnreadCounts(UUID userId) {
        List<Conversation> conversations = conversationRepository.findAllForUser(userId);
        if (conversations.isEmpty()) {
            return UnreadCountResponseDTO.builder().totalUnread(0).unreadConversations(0).build();
        }
        List<UUID> ids = conversations.stream().map(Conversation::getId).toList();
        List<Object[]> rows = messageRepository.countUnreadBatch(userId, ids);
        long total = 0;
        long unreadConvs = 0;
        for (Object[] row : rows) {
            long count = ((Number) row[1]).longValue();
            if (count > 0) {
                total += count;
                unreadConvs += 1;
            }
        }
        return UnreadCountResponseDTO.builder()
                .totalUnread(total)
                .unreadConversations(unreadConvs)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public void publishConversationUpdates(UUID conversationId) {
        Conversation conv = conversationRepository.findByIdWithDetails(conversationId).orElse(null);
        if (conv == null) return;
        UUID lowId = conv.getUserLowId();
        UUID highId = conv.getUserHighId();

        ConversationSummaryResponseDTO lowSummary = buildSummariesBatch(lowId, List.of(conv)).get(0);
        ConversationSummaryResponseDTO highSummary = buildSummariesBatch(highId, List.of(conv)).get(0);

        messagingTemplate.convertAndSendToUser(lowId.toString(), MessagingConstants.DEST_CONVERSATIONS, lowSummary);
        messagingTemplate.convertAndSendToUser(highId.toString(), MessagingConstants.DEST_CONVERSATIONS, highSummary);
    }

    private void createParticipants(Conversation conversation, User lowUser, User highUser) {
        participantRepository.saveAll(List.of(
                ConversationParticipant.builder().conversation(conversation).user(lowUser).build(),
                ConversationParticipant.builder().conversation(conversation).user(highUser).build()
        ));
    }

    private List<ConversationSummaryResponseDTO> buildSummariesBatch(UUID viewerId, List<Conversation> conversations) {
        List<UUID> convIds = conversations.stream().map(Conversation::getId).toList();
        Set<UUID> peerUserIds = new HashSet<>();
        Set<UUID> lastMsgIds = new HashSet<>();
        Set<UUID> revIds = new HashSet<>();

        for (Conversation c : conversations) {
            peerUserIds.add(c.getOtherUserId(viewerId));
            if (c.getLastMessageId() != null) lastMsgIds.add(c.getLastMessageId());
            if (c.getListing() != null && c.getListing().getPublishedRevisionId() != null) {
                revIds.add(c.getListing().getPublishedRevisionId());
            }
        }

        // Batch-load participants
        Map<UUID, ConversationParticipant> myPartMap = new HashMap<>();
        Map<UUID, ConversationParticipant> peerPartMap = new HashMap<>();
        for (ConversationParticipant cp : participantRepository.findAllByConversationIdInWithUser(convIds)) {
            if (cp.getUser().getId().equals(viewerId)) myPartMap.put(cp.getConversation().getId(), cp);
            else peerPartMap.put(cp.getConversation().getId(), cp);
        }

        // Batch-load peer profiles + flatmate discovery profile IDs
        Map<UUID, UserProfile> peerProfileMap = new HashMap<>();
        userProfileRepository.findAllByUserIdInWithUser(new ArrayList<>(peerUserIds))
                .forEach(up -> peerProfileMap.put(up.getUser().getId(), up));

        Map<UUID, UUID> peerFdpIdMap = new HashMap<>();
        for (FlatmateDiscoveryProfile fdp : discoveryProfileRepository.findAllByUserIdInWithUser(new ArrayList<>(peerUserIds))) {
            peerFdpIdMap.put(fdp.getUser().getId(), fdp.getId());
        }

        // Batch-load last messages
        Map<UUID, Message> lastMsgMap = new HashMap<>();
        if (!lastMsgIds.isEmpty()) {
            messageRepository.findAllByIdInWithSender(lastMsgIds)
                    .forEach(m -> lastMsgMap.put(m.getId(), m));
        }

        // Batch-load unread counts
        Map<UUID, Long> unreadMap = new HashMap<>();
        for (Object[] row : messageRepository.countUnreadBatch(viewerId, convIds)) {
            unreadMap.put((UUID) row[0], ((Number) row[1]).longValue());
        }

        // Batch-load published property revisions & cover photos (never exposes draft/private addresses!)
        Map<UUID, FlatListingRevision> revMap = new HashMap<>();
        Map<UUID, String> coverMap = new HashMap<>();
        if (!revIds.isEmpty()) {
            revisionRepository.findSummariesByIds(revIds).forEach(r -> revMap.put(r.getId(), r));
            for (ListingRevisionImage img : revisionImageRepository.findCoverImagesByRevisionIds(revIds)) {
                coverMap.put(img.getRevisionId(), img.getImage().getId().toString());
            }
        }

        List<ConversationSummaryResponseDTO> out = new ArrayList<>(conversations.size());
        for (Conversation c : conversations) {
            UUID peerId = c.getOtherUserId(viewerId);
            ConversationParticipant myPart = myPartMap.get(c.getId());
            ConversationParticipant peerPart = peerPartMap.get(c.getId());
            UserProfile peerProfile = peerProfileMap.get(peerId);
            User peerUser = peerPart != null ? peerPart.getUser() : (peerProfile != null ? peerProfile.getUser() : null);

            long myReadSeq = myPart != null ? myPart.getLastReadMessageSequence() : 0L;
            long peerReadSeq = peerPart != null ? peerPart.getLastReadMessageSequence() : 0L;
            long peerDelivSeq = peerPart != null ? peerPart.getLastDeliveredMessageSequence() : 0L;

            MessagingAuthorizationService.Eligibility el = authService.checkMessagingEligibility(viewerId, c);
            boolean online = !el.blocked() && presenceService.isOnline(peerId);

            String avatarUrl = null;
            if (!el.blocked() && peerProfile != null && peerProfile.getProfileImageKey() != null && !peerProfile.getProfileImageKey().isBlank()) {
                avatarUrl = "/api/v1/files/avatars/" + peerProfile.getProfileImageKey();
            }

            ConversationSummaryResponseDTO.PeerParticipantDTO peerDto = ConversationSummaryResponseDTO.PeerParticipantDTO.builder()
                    .userId(peerId)
                    .flatmateProfileId(peerFdpIdMap.get(peerId))
                    .displayName(peerUser != null ? peerUser.getFullName() : "FlatSync Member")
                    .avatarUrl(avatarUrl)
                    .emailVerified(peerUser != null && peerUser.isEmailVerified())
                    .online(online)
                    .build();

            ConversationSummaryResponseDTO.PropertyPreviewDTO propDto = null;
            if (c.getConversationType() == ConversationType.PROPERTY_ENQUIRY && c.getListing() != null) {
                FlatListing l = c.getListing();
                FlatListingRevision rev = l.getPublishedRevisionId() != null ? revMap.get(l.getPublishedRevisionId()) : null;
                boolean available = l.getStatus() == ListingStatus.ACTIVE && rev != null;
                String coverUrl = null;
                if (rev != null && coverMap.containsKey(rev.getId())) {
                    coverUrl = "/api/v1/listings/" + l.getId() + "/images/" + coverMap.get(rev.getId());
                }
                propDto = ConversationSummaryResponseDTO.PropertyPreviewDTO.builder()
                        .listingId(l.getId())
                        .title(rev != null ? rev.getListingTitle() : "Property listing")
                        .city(rev != null && rev.getLocation() != null ? rev.getLocation().getCity() : null)
                        .locality(rev != null && rev.getLocation() != null ? rev.getLocation().getLocality() : null)
                        .monthlyRent(rev != null && rev.getPricing() != null ? rev.getPricing().getMonthlyRent() : null)
                        .pricingBasis(rev != null && rev.getPricing() != null ? rev.getPricing().getPricingBasis() : null)
                        .status(l.getStatus())
                        .available(available)
                        .coverImageUrl(coverUrl)
                        .ownerId(l.getOwner() != null ? l.getOwner().getId() : null)
                        .build();
            }

            Message lastMsg = c.getLastMessageId() != null ? lastMsgMap.get(c.getLastMessageId()) : null;
            Long lastSeq = lastMsg != null ? lastMsg.getMessageSequence() : null;
            MessageStatus lastStatus = null;
            if (lastMsg != null) {
                boolean own = lastMsg.getSender().getId().equals(viewerId);
                lastStatus = messageMapper.resolveStatus(lastMsg.getMessageSequence(), own, peerDelivSeq, peerReadSeq);
            }

            boolean isInitiator = c.getEnquiryInitiator() != null && c.getEnquiryInitiator().getId().equals(viewerId);
            boolean incomingPending = c.getConversationType() == ConversationType.PROPERTY_ENQUIRY
                    && c.getEnquiryStatus() == EnquiryStatus.PENDING
                    && !isInitiator;
            boolean waitingOwner = c.getConversationType() == ConversationType.PROPERTY_ENQUIRY
                    && c.getEnquiryStatus() == EnquiryStatus.PENDING
                    && isInitiator
                    && !el.canSend()
                    && "ENQUIRY_WAITING".equals(el.readOnlyReason());

            out.add(ConversationSummaryResponseDTO.builder()
                    .id(c.getId())
                    .conversationType(c.getConversationType())
                    .enquiryStatus(c.getEnquiryStatus())
                    .enquiryInitiatorId(c.getEnquiryInitiator() != null ? c.getEnquiryInitiator().getId() : null)
                    .canSend(el.canSend())
                    .readOnlyReason(el.readOnlyReason())
                    .blocked(el.blocked())
                    .incomingPendingEnquiry(incomingPending)
                    .waitingForOwnerResponse(waitingOwner)
                    .unreadCount(unreadMap.getOrDefault(c.getId(), 0L))
                    .myLastReadSequence(myReadSeq)
                    .peerLastReadSequence(peerReadSeq)
                    .peerLastDeliveredSequence(peerDelivSeq)
                    .peer(peerDto)
                    .property(propDto)
                    .lastMessageId(lastMsg != null ? lastMsg.getId() : null)
                    .lastMessageSequence(lastSeq)
                    .lastMessagePreview(lastMsg != null ? messageMapper.toPreviewText(lastMsg.getContent()) : null)
                    .lastMessageSenderId(lastMsg != null ? lastMsg.getSender().getId() : null)
                    .lastMessageStatus(lastStatus)
                    .lastMessageAt(c.getLastMessageAt())
                    .updatedAt(c.getUpdatedAt())
                    .build());
        }
        return out;
    }
}
