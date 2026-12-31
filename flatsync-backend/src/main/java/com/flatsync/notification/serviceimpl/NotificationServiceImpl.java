package com.flatsync.notification.serviceimpl;

import com.flatsync.moderation.repository.UserBlockRepository;
import com.flatsync.notification.constants.NotificationConstants;
import com.flatsync.notification.entity.Notification;
import com.flatsync.notification.enums.NotificationCategory;
import com.flatsync.notification.enums.NotificationPriority;
import com.flatsync.notification.enums.NotificationType;
import com.flatsync.notification.event.NotificationEvent;
import com.flatsync.notification.exception.NotificationNotFoundException;
import com.flatsync.notification.mapper.NotificationMapper;
import com.flatsync.notification.repository.NotificationRepository;
import com.flatsync.notification.requestdtos.NotificationFilterRequestDTO;
import com.flatsync.notification.responsedtos.NotificationCountResponseDTO;
import com.flatsync.notification.responsedtos.NotificationPageResponseDTO;
import com.flatsync.notification.responsedtos.NotificationResponseDTO;
import com.flatsync.notification.service.NotificationDeliveryService;
import com.flatsync.notification.service.NotificationPreferenceService;
import com.flatsync.notification.service.NotificationService;
import com.flatsync.notification.validator.NotificationValidator;
import com.flatsync.profile.entity.UserProfile;
import com.flatsync.profile.repository.UserProfileRepository;
import com.flatsync.user.entity.User;
import com.flatsync.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final NotificationPreferenceService preferenceService;
    private final NotificationDeliveryService deliveryService;
    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;
    private final UserBlockRepository userBlockRepository;
    private final NotificationMapper mapper;
    private final NotificationValidator validator;

    @Override
    @Transactional(readOnly = true)
    public NotificationPageResponseDTO getNotifications(UUID userId, NotificationFilterRequestDTO filter) {
        int pageSize = validator.clampPageSize(filter != null ? filter.getLimit() : null);
        NotificationValidator.Cursor cursor = validator.parseCursor(filter != null ? filter.getCursor() : null);
        NotificationCategory category = filter != null ? filter.getCategory() : null;
        boolean unreadOnly = filter != null && Boolean.TRUE.equals(filter.getUnreadOnly());

        List<Notification> rows = notificationRepository.findFeed(
                userId,
                category,
                unreadOnly,
                cursor != null ? cursor.updatedAt() : null,
                cursor != null ? cursor.id() : null,
                PageRequest.of(0, pageSize + 1)
        );

        boolean hasMore = rows.size() > pageSize;
        List<Notification> slice = hasMore ? new ArrayList<>(rows.subList(0, pageSize)) : rows;

        List<NotificationResponseDTO> items = hydrateDtosBatch(userId, slice);
        String nextCursor = null;
        if (hasMore && !slice.isEmpty()) {
            Notification last = slice.get(slice.size() - 1);
            nextCursor = validator.encodeCursor(last.getUpdatedAt(), last.getId());
        }

        long unreadCount = notificationRepository.countUnread(userId);
        return NotificationPageResponseDTO.builder()
                .items(items)
                .nextCursor(nextCursor)
                .hasMore(hasMore)
                .unreadCount(unreadCount)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public NotificationCountResponseDTO getUnreadCount(UUID userId) {
        Map<String, Long> byCategory = new LinkedHashMap<>();
        for (NotificationCategory cat : NotificationCategory.values()) {
            byCategory.put(cat.name(), 0L);
        }
        long total = 0L;
        for (Object[] row : notificationRepository.countUnreadByCategory(userId)) {
            NotificationCategory cat = (NotificationCategory) row[0];
            long count = ((Number) row[1]).longValue();
            byCategory.put(cat.name(), count);
            total += count;
        }
        return NotificationCountResponseDTO.builder()
                .totalUnread(total)
                .byCategory(byCategory)
                .build();
    }

    @Override
    @Transactional
    public NotificationResponseDTO markAsRead(UUID userId, UUID notificationId) {
        Notification notification = notificationRepository.findActiveByIdAndRecipient(notificationId, userId)
                .orElseThrow(() -> new NotificationNotFoundException("Notification not found."));

        // Idempotent: return existing state if already read
        if (notification.isRead()) {
            return hydrateDtosBatch(userId, List.of(notification)).get(0);
        }

        notification.setRead(true);
        notification.setReadAt(Instant.now());
        notification = notificationRepository.saveAndFlush(notification);

        NotificationResponseDTO dto = hydrateDtosBatch(userId, List.of(notification)).get(0);
        long unread = notificationRepository.countUnread(userId);
        UUID id = notification.getId();
        Long version = notification.getVersion();
        afterCommit(() -> deliveryService.publishRead(userId, id, version, unread));
        return dto;
    }

    @Override
    @Transactional
    public int markAllAsRead(UUID userId) {
        Instant snapshotTime = Instant.now();
        int updated = notificationRepository.markAllReadBefore(userId, snapshotTime, snapshotTime);
        if (updated > 0) {
            long unread = notificationRepository.countUnread(userId);
            afterCommit(() -> deliveryService.publishAllRead(userId, List.of(), unread));
        }
        return updated;
    }

    @Override
    @Transactional
    public void deleteNotification(UUID userId, UUID notificationId) {
        Notification notification = notificationRepository.findActiveByIdAndRecipient(notificationId, userId)
                .orElseThrow(() -> new NotificationNotFoundException("Notification not found."));

        Instant now = Instant.now();
        notification.setDeletedAt(now);
        notificationRepository.saveAndFlush(notification);

        long unread = notificationRepository.countUnread(userId);
        UUID id = notification.getId();
        afterCommit(() -> deliveryService.publishDeleted(userId, id, unread));
    }

    @Override
    @Transactional
    public int clearReadNotifications(UUID userId) {
        return notificationRepository.softDeleteAllRead(userId, Instant.now());
    }

    @Override
    @Transactional
    public void markReadByReference(
            UUID recipientId,
            String referenceType,
            UUID referenceId,
            List<NotificationType> types
    ) {
        if (recipientId == null || referenceId == null || types == null || types.isEmpty()) {
            return;
        }
        List<Notification> unread = notificationRepository.findUnreadByReferenceAndTypes(
                recipientId, referenceType, referenceId, types);
        if (unread.isEmpty()) {
            return;
        }
        Instant now = Instant.now();
        List<UUID> ids = new ArrayList<>();
        for (Notification n : unread) {
            n.setRead(true);
            n.setReadAt(now);
            ids.add(n.getId());
        }
        notificationRepository.saveAllAndFlush(unread);
        long remaining = notificationRepository.countUnread(recipientId);
        afterCommit(() -> {
            for (UUID nid : ids) {
                deliveryService.publishRead(recipientId, nid, null, remaining);
            }
        });
    }

    @Override
    @Transactional
    public void processEvent(NotificationEvent event) {
        if (event == null || event.getRecipientId() == null || event.getType() == null || event.getCategory() == null) {
            return;
        }
        if (event.getDeduplicationKey() == null || event.getDeduplicationKey().isBlank()) {
            return;
        }
        UUID recipientId = event.getRecipientId();
        UUID actorId = event.getActorId();

        // Never self-notify actor actions unless explicitly system/listing/security
        if (actorId != null && actorId.equals(recipientId) && !event.isMandatory()
                && event.getCategory() != NotificationCategory.PROPERTIES
                && event.getCategory() != NotificationCategory.SYSTEM) {
            return;
        }

        // Enforce blocking rules on interpersonal notifications
        if (actorId != null && !actorId.equals(recipientId)
                && userBlockRepository.isBlockedEitherDirection(actorId, recipientId)) {
            return;
        }

        boolean isMandatory = event.isMandatory()
                || event.getPriority() == NotificationPriority.CRITICAL
                || event.getType() == NotificationType.SECURITY_ALERT;
        if (!preferenceService.isCategoryEnabled(recipientId, event.getCategory(), isMandatory)) {
            return;
        }

        // Strict idempotency check
        if (notificationRepository.existsByRecipientIdAndDeduplicationKey(recipientId, event.getDeduplicationKey())) {
            return;
        }

        User recipient = userRepository.findById(recipientId).orElse(null);
        if (recipient == null) {
            return;
        }
        User actor = (actorId != null && !actorId.equals(recipientId))
                ? userRepository.findById(actorId).orElse(null)
                : null;

        // Intelligent grouping for rapid unread messages in the same conversation
        if (event.isGroupable() && event.getGroupKey() != null && !event.getGroupKey().isBlank()) {
            List<Notification> existingGroup = notificationRepository.findUnreadByGroup(
                    recipientId, event.getGroupKey(), event.getType(), PageRequest.of(0, 1));
            if (!existingGroup.isEmpty()) {
                Notification grouped = existingGroup.get(0);
                int nextCount = (grouped.getGroupCount() == null ? 1 : grouped.getGroupCount()) + 1;
                grouped.setGroupCount(nextCount);
                String actorLabel = actor != null ? actor.getFullName() : "Someone";
                grouped.setMessage(validator.sanitizeText(
                        actorLabel + " sent you " + nextCount + " messages.",
                        NotificationConstants.MAX_MESSAGE_LENGTH
                ));
                grouped.setDeduplicationKey(event.getDeduplicationKey());
                Map<String, Object> nextMeta = grouped.getMetadata() == null
                        ? new HashMap<>()
                        : new HashMap<>(grouped.getMetadata());
                if (event.getMetadata() != null) {
                    nextMeta.putAll(sanitizeMetadata(event.getMetadata()));
                }
                nextMeta.put("count", nextCount);
                grouped.setMetadata(nextMeta);
                grouped.setUpdatedAt(Instant.now());
                grouped = notificationRepository.saveAndFlush(grouped);

                NotificationResponseDTO dto = hydrateDtosBatch(recipientId, List.of(grouped)).get(0);
                long unread = notificationRepository.countUnread(recipientId);
                afterCommit(() -> deliveryService.publishUpdated(recipientId, dto, unread));
                return;
            }
        }

        try {
            Notification saved = notificationRepository.saveAndFlush(Notification.builder()
                    .recipient(recipient)
                    .actor(actor)
                    .notificationType(event.getType())
                    .notificationCategory(event.getCategory())
                    .priority(event.getPriority() != null ? event.getPriority() : NotificationPriority.NORMAL)
                    .title(validator.sanitizeText(event.getTitle(), NotificationConstants.MAX_TITLE_LENGTH))
                    .message(validator.sanitizeText(event.getMessage(), NotificationConstants.MAX_MESSAGE_LENGTH))
                    .referenceType(event.getReferenceType())
                    .referenceId(event.getReferenceId())
                    .metadata(sanitizeMetadata(event.getMetadata()))
                    .deduplicationKey(event.getDeduplicationKey())
                    .groupKey(event.getGroupKey())
                    .groupCount(1)
                    .read(false)
                    .build());

            NotificationResponseDTO dto = hydrateDtosBatch(recipientId, List.of(saved)).get(0);
            long unread = notificationRepository.countUnread(recipientId);
            afterCommit(() -> deliveryService.publishCreated(recipientId, dto, unread));
        } catch (DataIntegrityViolationException duplicateEvent) {
            log.debug("Skipped duplicate notification recipientId={} dedupKey={}",
                    recipientId, event.getDeduplicationKey());
        }
    }

    private List<NotificationResponseDTO> hydrateDtosBatch(UUID recipientId, List<Notification> list) {
        if (list.isEmpty()) {
            return List.of();
        }
        Set<UUID> actorIds = new HashSet<>();
        for (Notification n : list) {
            if (n.getActor() != null) {
                actorIds.add(n.getActor().getId());
            }
        }
        Map<UUID, UserProfile> profileMap = new HashMap<>();
        Set<UUID> blockedActorIds = new HashSet<>();
        if (!actorIds.isEmpty()) {
            for (UserProfile profile : userProfileRepository.findAllByUserIdInWithUser(new ArrayList<>(actorIds))) {
                profileMap.put(profile.getUser().getId(), profile);
            }
            for (UUID aid : actorIds) {
                if (userBlockRepository.isBlockedEitherDirection(recipientId, aid)) {
                    blockedActorIds.add(aid);
                }
            }
        }

        List<NotificationResponseDTO> out = new ArrayList<>(list.size());
        for (Notification n : list) {
            NotificationResponseDTO dto = mapper.toResponseDTO(n);
            if (n.getActor() != null) {
                UUID aid = n.getActor().getId();
                if (blockedActorIds.contains(aid)) {
                    dto.setActorId(null);
                    dto.setActorName("FlatSync Member");
                    dto.setActorAvatarUrl(null);
                } else {
                    UserProfile prof = profileMap.get(aid);
                    if (prof != null && prof.getProfileImageKey() != null && !prof.getProfileImageKey().isBlank()) {
                        dto.setActorAvatarUrl("/api/v1/files/avatars/" + prof.getProfileImageKey());
                    }
                }
            }
            out.add(dto);
        }
        return out;
    }

    private Map<String, Object> sanitizeMetadata(Map<String, Object> raw) {
        if (raw == null || raw.isEmpty()) {
            return new HashMap<>();
        }
        // Only allow safe non-sensitive keys into JSONB metadata
        Set<String> allowed = Set.of("count", "listingTitle", "locality", "city", "conversationType", "status");
        Map<String, Object> safe = new HashMap<>();
        raw.forEach((k, v) -> {
            if (k != null && allowed.contains(k) && v != null) {
                safe.put(k, v);
            }
        });
        return safe;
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
