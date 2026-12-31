package com.flatsync.messaging.serviceimpl;

import com.flatsync.exception.ResourceNotFoundException;
import com.flatsync.messaging.constants.MessagingConstants;
import com.flatsync.messaging.entity.Conversation;
import com.flatsync.messaging.entity.ConversationParticipant;
import com.flatsync.messaging.entity.Message;
import com.flatsync.messaging.enums.ConversationType;
import com.flatsync.messaging.enums.EnquiryStatus;
import com.flatsync.messaging.enums.MessageType;
import com.flatsync.messaging.exception.ConversationNotFoundException;
import com.flatsync.messaging.exception.MessagingNotAllowedException;
import com.flatsync.messaging.mapper.MessageMapper;
import com.flatsync.messaging.repository.ConversationParticipantRepository;
import com.flatsync.messaging.repository.ConversationRepository;
import com.flatsync.messaging.repository.MessageRepository;
import com.flatsync.messaging.requestdtos.SendMessageRequestDTO;
import com.flatsync.messaging.responsedtos.MessageHistoryResponseDTO;
import com.flatsync.messaging.responsedtos.MessageNotificationDTO;
import com.flatsync.messaging.responsedtos.MessageReceiptResponseDTO;
import com.flatsync.messaging.responsedtos.MessageResponseDTO;
import com.flatsync.messaging.service.ConversationService;
import com.flatsync.messaging.service.MessageService;
import com.flatsync.messaging.service.MessagingAuthorizationService;
import com.flatsync.messaging.service.TypingService;
import com.flatsync.messaging.validator.MessageValidator;
import com.flatsync.notification.constants.NotificationConstants;
import com.flatsync.notification.enums.NotificationCategory;
import com.flatsync.notification.enums.NotificationPriority;
import com.flatsync.notification.enums.NotificationType;
import com.flatsync.notification.event.NotificationEvent;
import com.flatsync.notification.service.NotificationService;
import com.flatsync.listing.entity.FlatListingRevision;
import com.flatsync.listing.repository.ListingRevisionRepository;
import com.flatsync.user.entity.User;
import com.flatsync.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class MessageServiceImpl implements MessageService {

    private static final long MINUTE_MS = 60_000L;

    private final ConversationRepository conversationRepository;
    private final ConversationParticipantRepository participantRepository;
    private final MessageRepository messageRepository;
    private final UserRepository userRepository;
    private final MessagingAuthorizationService authService;
    private final ConversationService conversationService;
    private final TypingService typingService;
    private final MessageMapper messageMapper;
    private final MessageValidator messageValidator;
    private final SimpMessagingTemplate messagingTemplate;
    private final ApplicationEventPublisher eventPublisher;
    private final NotificationService notificationService;
    private final ListingRevisionRepository listingRevisionRepository;

    private final Map<UUID, Deque<Long>> rateBuckets = new ConcurrentHashMap<>();

    @Override
    @Transactional
    public MessageResponseDTO sendMessage(UUID senderId, SendMessageRequestDTO request) {
        String content = messageValidator.validateAndSanitizeContent(request.getContent());
        enforceRateLimit(senderId);

        // Lock conversation row for atomic, gap-free message sequence assignment
        Conversation conversation = conversationRepository.findByIdForUpdate(request.getConversationId())
                .orElseThrow(() -> new ConversationNotFoundException("Conversation not found."));
        if (!conversation.includesUser(senderId)) {
            throw new ConversationNotFoundException("Conversation not found.");
        }

        // Idempotent retry check: never create duplicate rows for the same clientMessageId
        Message existing = messageRepository
                .findBySenderIdAndClientMessageId(senderId, request.getClientMessageId())
                .orElse(null);
        if (existing != null) {
            if (!existing.getConversation().getId().equals(conversation.getId())) {
                throw new MessagingNotAllowedException("INVALID_CLIENT_MESSAGE_ID", "Client message ID already used.");
            }
            UUID peerId = conversation.getOtherUserId(senderId);
            ConversationParticipant peerPart = participantRepository
                    .findByConversationIdAndUserId(conversation.getId(), peerId).orElse(null);
            long pDeliv = peerPart != null ? peerPart.getLastDeliveredMessageSequence() : 0L;
            long pRead = peerPart != null ? peerPart.getLastReadMessageSequence() : 0L;
            return messageMapper.toDTO(existing, senderId, pDeliv, pRead);
        }

        authService.assertCanSend(senderId, conversation);

        // Auto-accept PENDING property enquiry when the listing owner replies
        boolean enquiryAutoAccepted = false;
        if (conversation.getConversationType() == ConversationType.PROPERTY_ENQUIRY
                && conversation.getEnquiryStatus() == EnquiryStatus.PENDING
                && conversation.getEnquiryInitiator() != null
                && !conversation.getEnquiryInitiator().getId().equals(senderId)) {
            conversation.setEnquiryStatus(EnquiryStatus.ACCEPTED);
            enquiryAutoAccepted = true;
        }

        User sender = userRepository.findById(senderId)
                .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "User account not found."));

        long seq = conversation.allocateNextSequence();
        Message saved = messageRepository.saveAndFlush(Message.builder()
                .conversation(conversation)
                .sender(sender)
                .clientMessageId(request.getClientMessageId())
                .messageSequence(seq)
                .messageType(MessageType.TEXT)
                .content(content)
                .build());

        conversation.setLastMessageId(saved.getId());
        conversation.setLastMessageAt(saved.getCreatedAt());
        conversationRepository.saveAndFlush(conversation);

        // Sender has inherently read their own message up to this sequence
        participantRepository.advanceReadSequence(conversation.getId(), senderId, seq);

        UUID peerId = conversation.getOtherUserId(senderId);
        ConversationParticipant peerPart = participantRepository
                .findByConversationIdAndUserId(conversation.getId(), peerId).orElse(null);
        long pDeliv = peerPart != null ? peerPart.getLastDeliveredMessageSequence() : 0L;
        long pRead = peerPart != null ? peerPart.getLastReadMessageSequence() : 0L;

        MessageResponseDTO senderDto = messageMapper.toDTO(saved, senderId, pDeliv, pRead);
        MessageResponseDTO peerDto = messageMapper.toDTO(saved, peerId, 0L, 0L);

        UUID convId = conversation.getId();
        boolean isInitialEnquiryMessage = conversation.getConversationType() == ConversationType.PROPERTY_ENQUIRY
                && seq == 1L
                && conversation.getEnquiryInitiator() != null
                && conversation.getEnquiryInitiator().getId().equals(senderId);

        String propTitle = null;
        String propLocality = null;
        if (conversation.getConversationType() == ConversationType.PROPERTY_ENQUIRY
                && conversation.getListing() != null
                && conversation.getListing().getPublishedRevisionId() != null) {
            FlatListingRevision rev = listingRevisionRepository
                    .findSummariesByIds(List.of(conversation.getListing().getPublishedRevisionId()))
                    .stream().findFirst().orElse(null);
            if (rev != null) {
                propTitle = rev.getListingTitle();
                if (rev.getLocation() != null) {
                    propLocality = rev.getLocation().getLocality();
                }
            }
        }
        if (propTitle == null && conversation.getConversationType() == ConversationType.PROPERTY_ENQUIRY) {
            propTitle = "Property enquiry";
        }

        // Emit exactly one domain notification per message (never duplicate enquiry + message)
        if (isInitialEnquiryMessage) {
            String desc = propTitle != null
                    ? sender.getFullName() + " is interested in " + propTitle + "."
                    : sender.getFullName() + " sent an enquiry about your property.";
            Map<String, Object> meta = new java.util.HashMap<>();
            if (propTitle != null) meta.put("listingTitle", propTitle);
            if (propLocality != null) meta.put("locality", propLocality);
            meta.put("conversationType", conversation.getConversationType().name());
            eventPublisher.publishEvent(NotificationEvent.builder()
                    .recipientId(peerId)
                    .actorId(senderId)
                    .type(NotificationType.PROPERTY_ENQUIRY_RECEIVED)
                    .category(NotificationCategory.ENQUIRIES)
                    .priority(NotificationPriority.HIGH)
                    .title("New property enquiry")
                    .message(desc)
                    .referenceType(NotificationConstants.REF_CONVERSATION)
                    .referenceId(convId)
                    .metadata(meta)
                    .deduplicationKey("enq_recv:" + convId)
                    .build());
        } else if (enquiryAutoAccepted) {
            eventPublisher.publishEvent(NotificationEvent.builder()
                    .recipientId(peerId)
                    .actorId(senderId)
                    .type(NotificationType.PROPERTY_ENQUIRY_ACCEPTED)
                    .category(NotificationCategory.ENQUIRIES)
                    .priority(NotificationPriority.NORMAL)
                    .title("Enquiry accepted")
                    .message("Your property enquiry has been accepted.")
                    .referenceType(NotificationConstants.REF_CONVERSATION)
                    .referenceId(convId)
                    .metadata(propTitle != null ? Map.of("listingTitle", propTitle) : Map.of())
                    .deduplicationKey("enq_acc:" + convId)
                    .build());
        } else {
            eventPublisher.publishEvent(NotificationEvent.builder()
                    .recipientId(peerId)
                    .actorId(senderId)
                    .type(NotificationType.NEW_MESSAGE)
                    .category(NotificationCategory.MESSAGES)
                    .priority(NotificationPriority.NORMAL)
                    .title("New message")
                    .message(sender.getFullName() + " sent you a message.")
                    .referenceType(NotificationConstants.REF_CONVERSATION)
                    .referenceId(convId)
                    .metadata(Map.of("conversationType", conversation.getConversationType().name(), "count", 1))
                    .deduplicationKey("msg:" + saved.getId())
                    .groupKey("conv:" + convId)
                    .groupable(true)
                    .build());
        }

        MessageNotificationDTO notification = MessageNotificationDTO.builder()
                .conversationId(convId)
                .messageId(saved.getId())
                .senderId(senderId)
                .senderName(sender.getFullName())
                .conversationType(conversation.getConversationType().name())
                .propertyTitle(propTitle)
                .timestamp(saved.getCreatedAt())
                .build();

        // Publish real-time STOMP events strictly AFTER PostgreSQL commit
        afterCommit(() -> {
            typingService.stopTyping(senderId, convId);
            messagingTemplate.convertAndSendToUser(senderId.toString(), MessagingConstants.DEST_MESSAGE_ACK, senderDto);
            messagingTemplate.convertAndSendToUser(senderId.toString(), MessagingConstants.DEST_MESSAGES, senderDto);
            if (!authService.isBlockedBetween(senderId, peerId)) {
                messagingTemplate.convertAndSendToUser(peerId.toString(), MessagingConstants.DEST_MESSAGES, peerDto);
                messagingTemplate.convertAndSendToUser(peerId.toString(), MessagingConstants.DEST_NOTIFICATIONS, notification);
            }
            conversationService.publishConversationUpdates(convId);
        });

        return senderDto;
    }

    @Override
    @Transactional(readOnly = true)
    public MessageHistoryResponseDTO getHistory(
            UUID userId,
            UUID conversationId,
            Long beforeSequence,
            Long afterSequence,
            Integer limit
    ) {
        Conversation conv = authService.requireParticipant(userId, conversationId);
        UUID peerId = conv.getOtherUserId(userId);
        int pageSize = messageValidator.clampHistoryLimit(limit);

        ConversationParticipant myPart = participantRepository
                .findByConversationIdAndUserId(conversationId, userId).orElse(null);
        ConversationParticipant peerPart = participantRepository
                .findByConversationIdAndUserId(conversationId, peerId).orElse(null);

        long myRead = myPart != null ? myPart.getLastReadMessageSequence() : 0L;
        long peerDeliv = peerPart != null ? peerPart.getLastDeliveredMessageSequence() : 0L;
        long peerRead = peerPart != null ? peerPart.getLastReadMessageSequence() : 0L;

        List<Message> rows;
        boolean hasMoreBefore = false;
        if (afterSequence != null) {
            rows = messageRepository.findAfterSequence(conversationId, afterSequence, PageRequest.of(0, pageSize));
        } else if (beforeSequence != null) {
            List<Message> desc = messageRepository.findBeforeSequence(conversationId, beforeSequence, PageRequest.of(0, pageSize + 1));
            hasMoreBefore = desc.size() > pageSize;
            rows = new ArrayList<>(hasMoreBefore ? desc.subList(0, pageSize) : desc);
            Collections.reverse(rows);
        } else {
            List<Message> desc = messageRepository.findLatest(conversationId, PageRequest.of(0, pageSize + 1));
            hasMoreBefore = desc.size() > pageSize;
            rows = new ArrayList<>(hasMoreBefore ? desc.subList(0, pageSize) : desc);
            Collections.reverse(rows);
        }

        List<MessageResponseDTO> items = rows.stream()
                .map(m -> messageMapper.toDTO(m, userId, peerDeliv, peerRead))
                .toList();

        Long oldest = items.isEmpty() ? null : items.get(0).getMessageSequence();
        Long newest = items.isEmpty() ? null : items.get(items.size() - 1).getMessageSequence();

        return MessageHistoryResponseDTO.builder()
                .items(items)
                .hasMoreBefore(hasMoreBefore)
                .oldestSequence(oldest)
                .newestSequence(newest)
                .myLastReadSequence(myRead)
                .peerLastReadSequence(peerRead)
                .peerLastDeliveredSequence(peerDeliv)
                .build();
    }

    @Override
    @Transactional
    public MessageReceiptResponseDTO markDelivered(UUID userId, UUID conversationId, long sequence) {
        Conversation conv = authService.requireParticipant(userId, conversationId);
        UUID peerId = conv.getOtherUserId(userId);
        long maxValid = Math.max(0L, conv.getNextMessageSequence() - 1L);
        long clamped = Math.min(sequence, maxValid);

        int updated = participantRepository.advanceDeliveredSequence(conversationId, userId, clamped);
        ConversationParticipant myPart = participantRepository
                .findByConversationIdAndUserId(conversationId, userId).orElse(null);

        MessageReceiptResponseDTO receipt = MessageReceiptResponseDTO.builder()
                .conversationId(conversationId)
                .userId(userId)
                .lastDeliveredMessageSequence(myPart != null ? myPart.getLastDeliveredMessageSequence() : clamped)
                .lastReadMessageSequence(myPart != null ? myPart.getLastReadMessageSequence() : 0L)
                .timestamp(Instant.now())
                .build();

        if (updated > 0 && !authService.isBlockedBetween(userId, peerId)) {
            afterCommit(() -> messagingTemplate.convertAndSendToUser(
                    peerId.toString(), MessagingConstants.DEST_RECEIPTS, receipt));
        }
        return receipt;
    }

    @Override
    @Transactional
    public MessageReceiptResponseDTO markRead(UUID userId, UUID conversationId, long sequence) {
        Conversation conv = authService.requireParticipant(userId, conversationId);
        UUID peerId = conv.getOtherUserId(userId);
        long maxValid = Math.max(0L, conv.getNextMessageSequence() - 1L);
        long clamped = Math.min(sequence, maxValid);

        int updated = participantRepository.advanceReadSequence(conversationId, userId, clamped);
        ConversationParticipant myPart = participantRepository
                .findByConversationIdAndUserId(conversationId, userId).orElse(null);

        MessageReceiptResponseDTO receipt = MessageReceiptResponseDTO.builder()
                .conversationId(conversationId)
                .userId(userId)
                .lastDeliveredMessageSequence(myPart != null ? myPart.getLastDeliveredMessageSequence() : clamped)
                .lastReadMessageSequence(myPart != null ? myPart.getLastReadMessageSequence() : clamped)
                .timestamp(Instant.now())
                .build();

        if (updated > 0) {
            // Sync corresponding message/enquiry notifications as read automatically
            notificationService.markReadByReference(
                    userId,
                    NotificationConstants.REF_CONVERSATION,
                    conversationId,
                    List.of(NotificationType.NEW_MESSAGE, NotificationType.PROPERTY_ENQUIRY_RECEIVED)
            );
            afterCommit(() -> {
                if (!authService.isBlockedBetween(userId, peerId)) {
                    messagingTemplate.convertAndSendToUser(
                            peerId.toString(), MessagingConstants.DEST_RECEIPTS, receipt);
                }
                // Sync other tabs of the same reader + refresh unread badges
                messagingTemplate.convertAndSendToUser(
                        userId.toString(), MessagingConstants.DEST_RECEIPTS, receipt);
                conversationService.publishConversationUpdates(conversationId);
            });
        }
        return receipt;
    }

    private void enforceRateLimit(UUID senderId) {
        long now = System.currentTimeMillis();
        Deque<Long> bucket = rateBuckets.computeIfAbsent(senderId, k -> new ArrayDeque<>());
        synchronized (bucket) {
            while (!bucket.isEmpty() && now - bucket.peekFirst() > MINUTE_MS) {
                bucket.pollFirst();
            }
            if (bucket.size() >= MessagingConstants.MAX_MESSAGES_PER_MINUTE) {
                throw new MessagingNotAllowedException("RATE_LIMITED", "Too many messages sent. Please wait a moment.");
            }
            bucket.addLast(now);
        }
    }

    private void afterCommit(Runnable task) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    task.run();
                }
            });
        } else {
            task.run();
        }
    }
}
