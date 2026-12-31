package com.flatsync.notification;

import com.flatsync.exception.BadRequestException;
import com.flatsync.moderation.repository.UserBlockRepository;
import com.flatsync.notification.entity.Notification;
import com.flatsync.notification.enums.NotificationCategory;
import com.flatsync.notification.enums.NotificationPriority;
import com.flatsync.notification.enums.NotificationType;
import com.flatsync.notification.event.NotificationEvent;
import com.flatsync.notification.exception.NotificationNotFoundException;
import com.flatsync.notification.mapper.NotificationMapper;
import com.flatsync.notification.repository.NotificationRepository;
import com.flatsync.notification.responsedtos.NotificationResponseDTO;
import com.flatsync.notification.service.NotificationDeliveryService;
import com.flatsync.notification.service.NotificationPreferenceService;
import com.flatsync.notification.serviceimpl.NotificationServiceImpl;
import com.flatsync.notification.validator.NotificationValidator;
import com.flatsync.profile.repository.UserProfileRepository;
import com.flatsync.user.entity.User;
import com.flatsync.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationModuleTest {

    @Mock private NotificationRepository notificationRepository;
    @Mock private NotificationPreferenceService preferenceService;
    @Mock private NotificationDeliveryService deliveryService;
    @Mock private UserRepository userRepository;
    @Mock private UserProfileRepository userProfileRepository;
    @Mock private UserBlockRepository userBlockRepository;
    @Mock private NotificationMapper mapper;

    private NotificationValidator validator;
    private NotificationServiceImpl service;

    @BeforeEach
    void setUp() {
        validator = new NotificationValidator();
        service = new NotificationServiceImpl(
                notificationRepository,
                preferenceService,
                deliveryService,
                userRepository,
                userProfileRepository,
                userBlockRepository,
                mapper,
                validator
        );
    }

    @Test
    void disabledPreferenceSkipsOptionalNotification() {
        UUID recipientId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        when(userBlockRepository.isBlockedEitherDirection(actorId, recipientId)).thenReturn(false);
        when(preferenceService.isCategoryEnabled(recipientId, NotificationCategory.MESSAGES, false)).thenReturn(false);

        service.processEvent(NotificationEvent.builder()
                .recipientId(recipientId)
                .actorId(actorId)
                .type(NotificationType.NEW_MESSAGE)
                .category(NotificationCategory.MESSAGES)
                .title("New message")
                .message("Rahul sent you a message.")
                .deduplicationKey("msg:1")
                .build());

        verify(notificationRepository, never()).saveAndFlush(any());
        verify(deliveryService, never()).publishCreated(any(), any(), anyLong());
    }

    @Test
    void mandatorySecurityAlertBypassesPreferenceToggle() {
        UUID recipientId = UUID.randomUUID();
        User recipient = User.builder().fullName("Nandan").build();
        ReflectionTestUtils.setField(recipient, "id", recipientId);
        Notification saved = Notification.builder()
                .id(UUID.randomUUID())
                .recipient(recipient)
                .notificationType(NotificationType.SECURITY_ALERT)
                .notificationCategory(NotificationCategory.SYSTEM)
                .priority(NotificationPriority.CRITICAL)
                .title("Security alert")
                .message("Your password was changed.")
                .deduplicationKey("sec:1")
                .build();

        when(preferenceService.isCategoryEnabled(recipientId, NotificationCategory.SYSTEM, true)).thenReturn(true);
        when(notificationRepository.existsByRecipientIdAndDeduplicationKey(recipientId, "sec:1")).thenReturn(false);
        when(userRepository.findById(recipientId)).thenReturn(Optional.of(recipient));
        when(notificationRepository.saveAndFlush(any(Notification.class))).thenReturn(saved);
        when(notificationRepository.countUnread(recipientId)).thenReturn(1L);
        when(mapper.toResponseDTO(saved)).thenReturn(NotificationResponseDTO.builder()
                .id(saved.getId()).type(NotificationType.SECURITY_ALERT).version(0L).build());

        service.processEvent(NotificationEvent.builder()
                .recipientId(recipientId)
                .type(NotificationType.SECURITY_ALERT)
                .category(NotificationCategory.SYSTEM)
                .priority(NotificationPriority.CRITICAL)
                .mandatory(true)
                .title("Security alert")
                .message("Your password was changed.")
                .deduplicationKey("sec:1")
                .build());

        verify(preferenceService).isCategoryEnabled(recipientId, NotificationCategory.SYSTEM, true);
        verify(notificationRepository).saveAndFlush(any(Notification.class));
        verify(deliveryService).publishCreated(eq(recipientId), any(), eq(1L));
    }

    @Test
    void blockedUsersNeverGenerateInteractionAlerts() {
        UUID recipientId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        when(userBlockRepository.isBlockedEitherDirection(actorId, recipientId)).thenReturn(true);

        service.processEvent(NotificationEvent.builder()
                .recipientId(recipientId)
                .actorId(actorId)
                .type(NotificationType.CONNECTION_REQUEST_RECEIVED)
                .category(NotificationCategory.CONNECTIONS)
                .title("New connection request")
                .message("Blocked user sent request.")
                .deduplicationKey("conn_req:1")
                .build());

        verify(notificationRepository, never()).saveAndFlush(any());
        verify(deliveryService, never()).publishCreated(any(), any(), anyLong());
    }

    @Test
    void duplicateDeduplicationKeyIsIgnoredIdempotently() {
        UUID recipientId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        when(userBlockRepository.isBlockedEitherDirection(actorId, recipientId)).thenReturn(false);
        when(preferenceService.isCategoryEnabled(recipientId, NotificationCategory.CONNECTIONS, false)).thenReturn(true);
        when(notificationRepository.existsByRecipientIdAndDeduplicationKey(recipientId, "conn_acc:42")).thenReturn(true);

        service.processEvent(NotificationEvent.builder()
                .recipientId(recipientId)
                .actorId(actorId)
                .type(NotificationType.CONNECTION_REQUEST_ACCEPTED)
                .category(NotificationCategory.CONNECTIONS)
                .title("Connection accepted")
                .message("Accepted.")
                .deduplicationKey("conn_acc:42")
                .build());

        verify(notificationRepository, never()).saveAndFlush(any());
    }

    @Test
    void multipleUnreadMessagesGroupIntoSingleNotification() {
        UUID recipientId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        UUID convId = UUID.randomUUID();
        User recipient = User.builder().fullName("Diya").build();
        ReflectionTestUtils.setField(recipient, "id", recipientId);
        User actor = User.builder().fullName("Rahul").build();
        ReflectionTestUtils.setField(actor, "id", actorId);

        Notification existing = Notification.builder()
                .id(UUID.randomUUID())
                .recipient(recipient)
                .actor(actor)
                .notificationType(NotificationType.NEW_MESSAGE)
                .notificationCategory(NotificationCategory.MESSAGES)
                .title("New message")
                .message("Rahul sent you a message.")
                .groupKey("conv:" + convId)
                .groupCount(3)
                .read(false)
                .deduplicationKey("msg:3")
                .build();

        when(userBlockRepository.isBlockedEitherDirection(actorId, recipientId)).thenReturn(false);
        when(preferenceService.isCategoryEnabled(recipientId, NotificationCategory.MESSAGES, false)).thenReturn(true);
        when(notificationRepository.existsByRecipientIdAndDeduplicationKey(recipientId, "msg:4")).thenReturn(false);
        when(userRepository.findById(recipientId)).thenReturn(Optional.of(recipient));
        when(userRepository.findById(actorId)).thenReturn(Optional.of(actor));
        when(notificationRepository.findUnreadByGroup(eq(recipientId), eq("conv:" + convId),
                eq(NotificationType.NEW_MESSAGE), any(Pageable.class)))
                .thenReturn(List.of(existing));
        when(notificationRepository.saveAndFlush(existing)).thenReturn(existing);
        when(notificationRepository.countUnread(recipientId)).thenReturn(1L);
        when(userProfileRepository.findAllByUserIdInWithUser(anyList())).thenReturn(List.of());
        when(mapper.toResponseDTO(existing)).thenReturn(NotificationResponseDTO.builder()
                .id(existing.getId()).type(NotificationType.NEW_MESSAGE).groupCount(4).version(1L).build());

        service.processEvent(NotificationEvent.builder()
                .recipientId(recipientId)
                .actorId(actorId)
                .type(NotificationType.NEW_MESSAGE)
                .category(NotificationCategory.MESSAGES)
                .title("New message")
                .message("Rahul sent you a message.")
                .referenceType("CONVERSATION")
                .referenceId(convId)
                .metadata(Map.of("conversationType", "FLATMATE", "count", 1))
                .deduplicationKey("msg:4")
                .groupKey("conv:" + convId)
                .groupable(true)
                .build());

        assertEquals(4, existing.getGroupCount());
        assertEquals("Rahul sent you 4 messages.", existing.getMessage());
        verify(deliveryService).publishUpdated(eq(recipientId), any(), eq(1L));
        verify(deliveryService, never()).publishCreated(any(), any(), anyLong());
    }

    @Test
    void markAsReadIsIdempotentAndCrossUserThrowsNotFound() {
        UUID userId = UUID.randomUUID();
        UUID notifId = UUID.randomUUID();
        Notification alreadyRead = Notification.builder()
                .id(notifId)
                .read(true)
                .readAt(Instant.now())
                .build();

        when(notificationRepository.findActiveByIdAndRecipient(notifId, userId)).thenReturn(Optional.of(alreadyRead));
        when(mapper.toResponseDTO(alreadyRead)).thenReturn(NotificationResponseDTO.builder().id(notifId).read(true).build());

        NotificationResponseDTO res = service.markAsRead(userId, notifId);
        assertTrue(res.isRead());
        verify(notificationRepository, never()).saveAndFlush(any());
        verify(deliveryService, never()).publishRead(any(), any(), any(), anyLong());

        UUID otherUser = UUID.randomUUID();
        when(notificationRepository.findActiveByIdAndRecipient(notifId, otherUser)).thenReturn(Optional.empty());
        assertThrows(NotificationNotFoundException.class, () -> service.markAsRead(otherUser, notifId));
    }

    @Test
    void cursorEncodeDecodeRoundTripAndInvalidThrows() {
        Instant now = Instant.now();
        UUID id = UUID.randomUUID();
        String encoded = validator.encodeCursor(now, id);
        NotificationValidator.Cursor parsed = validator.parseCursor(encoded);
        assertNotNull(parsed);
        assertEquals(now, parsed.updatedAt());
        assertEquals(id, parsed.id());

        assertThrows(BadRequestException.class, () -> validator.parseCursor("not-a-valid-cursor!!!"));
    }
}
