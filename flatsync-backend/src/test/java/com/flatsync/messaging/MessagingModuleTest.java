package com.flatsync.messaging;

import com.flatsync.connection.entity.ConnectionRequest;
import com.flatsync.connection.enums.ConnectionStatus;
import com.flatsync.connection.repository.ConnectionRequestRepository;
import com.flatsync.listing.entity.FlatListing;
import com.flatsync.listing.enums.ListingStatus;
import com.flatsync.messaging.entity.Conversation;
import com.flatsync.messaging.entity.ConversationParticipant;
import com.flatsync.messaging.entity.Message;
import com.flatsync.messaging.enums.ConversationType;
import com.flatsync.messaging.enums.EnquiryStatus;
import com.flatsync.messaging.enums.MessageType;
import com.flatsync.messaging.exception.ConversationNotFoundException;
import com.flatsync.messaging.exception.InvalidMessageException;
import com.flatsync.messaging.exception.MessagingNotAllowedException;
import com.flatsync.messaging.mapper.MessageMapper;
import com.flatsync.messaging.repository.ConversationParticipantRepository;
import com.flatsync.messaging.repository.ConversationRepository;
import com.flatsync.messaging.repository.MessageRepository;
import com.flatsync.messaging.requestdtos.SendMessageRequestDTO;
import com.flatsync.messaging.service.ConversationService;
import com.flatsync.messaging.service.MessagingAuthorizationService;
import com.flatsync.messaging.service.TypingService;
import com.flatsync.messaging.serviceimpl.MessageServiceImpl;
import com.flatsync.messaging.serviceimpl.MessagingAuthorizationServiceImpl;
import com.flatsync.listing.repository.ListingRevisionRepository;
import com.flatsync.messaging.validator.MessageValidator;
import com.flatsync.moderation.repository.UserBlockRepository;
import com.flatsync.notification.service.NotificationService;
import com.flatsync.user.entity.User;
import com.flatsync.user.enums.AccountStatus;
import com.flatsync.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MessagingModuleTest {

    @Mock private ConversationRepository conversationRepository;
    @Mock private ConversationParticipantRepository participantRepository;
    @Mock private MessageRepository messageRepository;
    @Mock private ConnectionRequestRepository connectionRequestRepository;
    @Mock private UserBlockRepository userBlockRepository;
    @Mock private UserRepository userRepository;
    @Mock private ConversationService conversationService;
    @Mock private TypingService typingService;
    @Mock private SimpMessagingTemplate messagingTemplate;
    @Mock private ApplicationEventPublisher eventPublisher;
    @Mock private NotificationService notificationService;
    @Mock private ListingRevisionRepository listingRevisionRepository;

    @Test
    void canonicalPair_usesUnsignedOrderMatchingPostgres() {
        UUID low = UUID.fromString("254ab695-c556-4fc5-91f6-02680a57fc13");
        UUID high = UUID.fromString("cc56ab63-f715-4558-a971-6b05451c28ce");
        UUID[] pair = Conversation.canonicalPair(high, low);
        assertThat(pair[0]).isEqualTo(low);
        assertThat(pair[1]).isEqualTo(high);
    }

    @Test
    void messageValidator_enforcesBlankAndMaxLengthRules() {
        MessageValidator validator = new MessageValidator();
        assertThatThrownBy(() -> validator.validateAndSanitizeContent("   \n\t "))
                .isInstanceOf(InvalidMessageException.class);
        assertThatThrownBy(() -> validator.validateAndSanitizeContent("a".repeat(4001)))
                .isInstanceOf(InvalidMessageException.class);
        assertThat(validator.validateAndSanitizeContent("  Hello\r\nWorld  "))
                .isEqualTo("Hello\nWorld");
    }

    @Test
    void authorization_enforcesConnectionBlockAndSingleIntroRules() {
        MessagingAuthorizationServiceImpl auth = new MessagingAuthorizationServiceImpl(
                conversationRepository, connectionRequestRepository, userBlockRepository, userRepository, messageRepository
        );

        UUID low = UUID.fromString("11111111-1111-1111-1111-111111111111");
        UUID high = UUID.fromString("22222222-2222-2222-2222-222222222222");
        User uLow = User.builder().accountStatus(AccountStatus.ACTIVE).emailVerified(true).build();
        User uHigh = User.builder().accountStatus(AccountStatus.ACTIVE).emailVerified(true).build();
        ReflectionTestUtils.setField(uLow, "id", low);
        ReflectionTestUtils.setField(uHigh, "id", high);

        Conversation flatmateConv = Conversation.builder()
                .id(UUID.randomUUID()).conversationType(ConversationType.FLATMATE)
                .userLowId(low).userHighId(high).build();

        // Blocked -> denied
        when(userBlockRepository.isBlockedEitherDirection(low, high)).thenReturn(true);
        assertThat(auth.checkMessagingEligibility(low, flatmateConv).readOnlyReason()).isEqualTo("BLOCKED");

        // Unblocked, removed connection -> read-only
        when(userBlockRepository.isBlockedEitherDirection(low, high)).thenReturn(false);
        when(userRepository.findById(low)).thenReturn(Optional.of(uLow));
        when(userRepository.findById(high)).thenReturn(Optional.of(uHigh));
        when(connectionRequestRepository.findActiveForPair(low, high)).thenReturn(Optional.empty());
        assertThat(auth.checkMessagingEligibility(low, flatmateConv).readOnlyReason()).isEqualTo("CONNECTION_REMOVED");

        // Accepted connection -> allowed
        when(connectionRequestRepository.findActiveForPair(low, high)).thenReturn(Optional.of(
                ConnectionRequest.builder().status(ConnectionStatus.ACCEPTED).build()));
        assertThat(auth.checkMessagingEligibility(low, flatmateConv).canSend()).isTrue();

        // Pending property enquiry: seeker allowed 1 intro message, then blocked until owner replies
        FlatListing activeListing = FlatListing.builder().status(ListingStatus.ACTIVE).build();
        ReflectionTestUtils.setField(activeListing, "id", UUID.randomUUID());
        Conversation enquiry = Conversation.builder()
                .id(UUID.randomUUID()).conversationType(ConversationType.PROPERTY_ENQUIRY)
                .userLowId(low).userHighId(high).listing(activeListing)
                .enquiryInitiator(uLow).enquiryStatus(EnquiryStatus.PENDING).build();

        when(messageRepository.countByConversationIdAndSenderId(enquiry.getId(), low)).thenReturn(0L);
        assertThat(auth.checkMessagingEligibility(low, enquiry).canSend()).isTrue();

        when(messageRepository.countByConversationIdAndSenderId(enquiry.getId(), low)).thenReturn(1L);
        assertThat(auth.checkMessagingEligibility(low, enquiry).readOnlyReason()).isEqualTo("ENQUIRY_WAITING");
        assertThat(auth.checkMessagingEligibility(high, enquiry).canSend()).isTrue();
    }

    @Test
    void messageService_idempotentRetryDoesNotDuplicateAndOwnerReplyAutoAccepts() {
        MessagingAuthorizationService auth = org.mockito.Mockito.mock(MessagingAuthorizationService.class);
        MessageServiceImpl svc = new MessageServiceImpl(
                conversationRepository, participantRepository, messageRepository, userRepository,
                auth, conversationService, typingService, new MessageMapper(), new MessageValidator(),
                messagingTemplate, eventPublisher, notificationService, listingRevisionRepository
        );

        UUID seekerId = UUID.fromString("11111111-1111-1111-1111-111111111111");
        UUID ownerId = UUID.fromString("22222222-2222-2222-2222-222222222222");
        UUID outsiderId = UUID.fromString("33333333-3333-3333-3333-333333333333");
        UUID convId = UUID.randomUUID();
        UUID clientMsgId = UUID.randomUUID();

        User seeker = User.builder().fullName("Seeker").build();
        ReflectionTestUtils.setField(seeker, "id", seekerId);
        User owner = User.builder().fullName("Owner").build();
        ReflectionTestUtils.setField(owner, "id", ownerId);

        Conversation enquiry = Conversation.builder()
                .id(convId).conversationType(ConversationType.PROPERTY_ENQUIRY)
                .userLowId(seekerId).userHighId(ownerId)
                .enquiryInitiator(seeker).enquiryStatus(EnquiryStatus.PENDING)
                .nextMessageSequence(2L).build();

        // Outsider denied
        when(conversationRepository.findByIdForUpdate(convId)).thenReturn(Optional.of(enquiry));
        assertThatThrownBy(() -> svc.sendMessage(outsiderId, new SendMessageRequestDTO(convId, clientMsgId, "hi")))
                .isInstanceOf(ConversationNotFoundException.class);

        // Idempotent retry returns existing message without saving a new row
        Message existing = Message.builder()
                .id(UUID.randomUUID()).conversation(enquiry).sender(seeker)
                .clientMessageId(clientMsgId).messageSequence(1L)
                .messageType(MessageType.TEXT).content("Hi!").createdAt(Instant.now()).build();
        when(messageRepository.findBySenderIdAndClientMessageId(seekerId, clientMsgId))
                .thenReturn(Optional.of(existing));
        when(participantRepository.findByConversationIdAndUserId(convId, ownerId))
                .thenReturn(Optional.of(ConversationParticipant.builder().lastDeliveredMessageSequence(1L).lastReadMessageSequence(0L).build()));

        var retryRes = svc.sendMessage(seekerId, new SendMessageRequestDTO(convId, clientMsgId, "Hi!"));
        assertThat(retryRes.getMessageSequence()).isEqualTo(1L);
        verify(messageRepository, never()).saveAndFlush(any(Message.class));

        // Owner reply auto-accepts PENDING enquiry
        UUID ownerMsgId = UUID.randomUUID();
        when(messageRepository.findBySenderIdAndClientMessageId(ownerId, ownerMsgId)).thenReturn(Optional.empty());
        when(userRepository.findById(ownerId)).thenReturn(Optional.of(owner));
        when(messageRepository.saveAndFlush(any(Message.class))).thenAnswer(inv -> {
            Message m = inv.getArgument(0);
            m.setId(UUID.randomUUID());
            m.setCreatedAt(Instant.now());
            return m;
        });

        var ownerRes = svc.sendMessage(ownerId, new SendMessageRequestDTO(convId, ownerMsgId, "Yes, available!"));
        assertThat(ownerRes.getMessageSequence()).isEqualTo(2L);
        assertThat(enquiry.getEnquiryStatus()).isEqualTo(EnquiryStatus.ACCEPTED);
    }
}
