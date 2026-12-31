package com.flatsync.messaging.serviceimpl;

import com.flatsync.exception.BadRequestException;
import com.flatsync.messaging.entity.Conversation;
import com.flatsync.messaging.enums.ConversationType;
import com.flatsync.messaging.enums.EnquiryStatus;
import com.flatsync.messaging.exception.MessagingNotAllowedException;
import com.flatsync.messaging.repository.ConversationRepository;
import com.flatsync.messaging.responsedtos.ConversationSummaryResponseDTO;
import com.flatsync.messaging.service.ConversationService;
import com.flatsync.messaging.service.MessagingAuthorizationService;
import com.flatsync.messaging.service.PropertyEnquiryService;
import com.flatsync.notification.constants.NotificationConstants;
import com.flatsync.notification.enums.NotificationCategory;
import com.flatsync.notification.enums.NotificationPriority;
import com.flatsync.notification.enums.NotificationType;
import com.flatsync.notification.event.NotificationEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PropertyEnquiryServiceImpl implements PropertyEnquiryService {

    private final ConversationRepository conversationRepository;
    private final MessagingAuthorizationService authService;
    private final ConversationService conversationService;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    @Transactional
    public ConversationSummaryResponseDTO acceptEnquiry(UUID ownerId, UUID conversationId) {
        Conversation conv = requireOwnerPendingEnquiry(ownerId, conversationId);
        if (authService.isBlockedBetween(ownerId, conv.getOtherUserId(ownerId))) {
            throw new MessagingNotAllowedException("BLOCKED", "Action is unavailable for a blocked user.");
        }
        conv.setEnquiryStatus(EnquiryStatus.ACCEPTED);
        conversationRepository.saveAndFlush(conv);
        if (conv.getEnquiryInitiator() != null) {
            eventPublisher.publishEvent(NotificationEvent.builder()
                    .recipientId(conv.getEnquiryInitiator().getId())
                    .actorId(ownerId)
                    .type(NotificationType.PROPERTY_ENQUIRY_ACCEPTED)
                    .category(NotificationCategory.ENQUIRIES)
                    .priority(NotificationPriority.NORMAL)
                    .title("Enquiry accepted")
                    .message("Your property enquiry has been accepted.")
                    .referenceType(NotificationConstants.REF_CONVERSATION)
                    .referenceId(conversationId)
                    .deduplicationKey("enq_acc:" + conversationId)
                    .build());
        }
        publishAfterCommit(conversationId);
        return conversationService.getConversationSummary(ownerId, conversationId);
    }

    @Override
    @Transactional
    public ConversationSummaryResponseDTO declineEnquiry(UUID ownerId, UUID conversationId) {
        Conversation conv = requireOwnerPendingEnquiry(ownerId, conversationId);
        conv.setEnquiryStatus(EnquiryStatus.DECLINED);
        conversationRepository.saveAndFlush(conv);
        if (conv.getEnquiryInitiator() != null) {
            eventPublisher.publishEvent(NotificationEvent.builder()
                    .recipientId(conv.getEnquiryInitiator().getId())
                    .actorId(ownerId)
                    .type(NotificationType.PROPERTY_ENQUIRY_DECLINED)
                    .category(NotificationCategory.ENQUIRIES)
                    .priority(NotificationPriority.NORMAL)
                    .title("Enquiry declined")
                    .message("Your property enquiry was declined.")
                    .referenceType(NotificationConstants.REF_CONVERSATION)
                    .referenceId(conversationId)
                    .deduplicationKey("enq_dec:" + conversationId)
                    .build());
        }
        publishAfterCommit(conversationId);
        return conversationService.getConversationSummary(ownerId, conversationId);
    }

    private Conversation requireOwnerPendingEnquiry(UUID ownerId, UUID conversationId) {
        Conversation conv = authService.requireParticipant(ownerId, conversationId);
        if (conv.getConversationType() != ConversationType.PROPERTY_ENQUIRY) {
            throw new BadRequestException("NOT_PROPERTY_ENQUIRY", "This action applies only to property enquiries.");
        }
        if (conv.getEnquiryInitiator() != null && conv.getEnquiryInitiator().getId().equals(ownerId)) {
            throw new MessagingNotAllowedException("OWNER_ONLY", "Only the listing owner can accept or decline an enquiry.");
        }
        if (conv.getEnquiryStatus() != EnquiryStatus.PENDING) {
            throw new BadRequestException("ENQUIRY_NOT_PENDING", "This enquiry has already been responded to.");
        }
        return conv;
    }

    private void publishAfterCommit(UUID conversationId) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    conversationService.publishConversationUpdates(conversationId);
                }
            });
        } else {
            conversationService.publishConversationUpdates(conversationId);
        }
    }
}
