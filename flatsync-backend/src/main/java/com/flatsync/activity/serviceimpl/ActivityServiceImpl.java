package com.flatsync.activity.serviceimpl;

import com.flatsync.activity.entity.UserActivity;
import com.flatsync.activity.enums.ActivityType;
import com.flatsync.activity.repository.UserActivityRepository;
import com.flatsync.activity.responsedtos.ActivityResponseDTO;
import com.flatsync.activity.service.ActivityService;
import com.flatsync.listing.entity.FlatListing;
import com.flatsync.listing.entity.FlatListingRevision;
import com.flatsync.listing.enums.ListingStatus;
import com.flatsync.listing.repository.ListingRepository;
import com.flatsync.listing.repository.ListingRevisionRepository;
import com.flatsync.user.entity.User;
import com.flatsync.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ActivityServiceImpl implements ActivityService {

    private static final int DEDUPE_WINDOW_SECONDS = 5;

    private final UserActivityRepository activityRepository;
    private final UserRepository userRepository;
    private final ListingRepository listingRepository;
    private final ListingRevisionRepository revisionRepository;

    @Override
    @Transactional
    public void recordActivity(UUID userId, ActivityType type, UUID referenceId, String referenceType) {
        if (userId == null || type == null) return;
        try {
            Instant dedupeCutoff = Instant.now().minusSeconds(DEDUPE_WINDOW_SECONDS);
            if (activityRepository.existsByUserIdAndActivityTypeAndReferenceIdAndCreatedAtAfter(
                    userId, type, referenceId, dedupeCutoff)) {
                return;
            }
            User user = userRepository.getReferenceById(userId);
            activityRepository.save(UserActivity.builder()
                    .user(user)
                    .activityType(type)
                    .referenceId(referenceId)
                    .referenceType(referenceType)
                    .build());
        } catch (Exception ex) {
            log.warn("Failed to record activity type={} for userId={}: {}", type, userId, ex.getClass().getSimpleName());
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<ActivityResponseDTO> getRecentActivities(UUID userId, int limit) {
        int safeLimit = Math.min(20, Math.max(1, limit));
        List<UserActivity> events = activityRepository
                .findByUserIdOrderByCreatedAtDesc(userId, PageRequest.of(0, safeLimit))
                .getContent();

        if (events.isEmpty()) return List.of();

        List<UUID> listingIds = events.stream()
                .filter(e -> "LISTING".equalsIgnoreCase(e.getReferenceType()) && e.getReferenceId() != null)
                .map(UserActivity::getReferenceId)
                .distinct()
                .toList();

        Map<UUID, FlatListing> listingMap = new HashMap<>();
        Map<UUID, FlatListingRevision> revMap = new HashMap<>();
        if (!listingIds.isEmpty()) {
            List<FlatListing> found = listingRepository.findAllById(listingIds);
            found.forEach(l -> listingMap.put(l.getId(), l));
            List<UUID> revIds = found.stream()
                    .map(l -> l.getPublishedRevisionId() != null ? l.getPublishedRevisionId() : l.getDraftRevisionId())
                    .filter(Objects::nonNull)
                    .distinct()
                    .toList();
            if (!revIds.isEmpty()) {
                revisionRepository.findSummariesByIds(revIds).forEach(r -> revMap.put(r.getId(), r));
            }
        }

        return events.stream()
                .map(e -> toDTO(e, listingMap, revMap))
                .toList();
    }

    private ActivityResponseDTO toDTO(
            UserActivity event,
            Map<UUID, FlatListing> listingMap,
            Map<UUID, FlatListingRevision> revMap
    ) {
        String resourceTitle = null;
        boolean accessible = false;
        String targetPath = null;

        if ("LISTING".equalsIgnoreCase(event.getReferenceType()) && event.getReferenceId() != null) {
            FlatListing listing = listingMap.get(event.getReferenceId());
            if (listing != null && listing.getStatus() != ListingStatus.REMOVED) {
                accessible = true;
                UUID revId = listing.getPublishedRevisionId() != null
                        ? listing.getPublishedRevisionId()
                        : listing.getDraftRevisionId();
                FlatListingRevision rev = revId == null ? null : revMap.get(revId);
                if (rev != null && rev.getListingTitle() != null && !rev.getListingTitle().isBlank()) {
                    resourceTitle = rev.getListingTitle();
                }
                if (listing.getStatus() == ListingStatus.DRAFT) {
                    targetPath = "/listings/" + listing.getId() + "/edit";
                } else {
                    targetPath = "/listings/" + listing.getId() + "/preview";
                }
            }
        } else if (event.getActivityType() == ActivityType.EMAIL_VERIFIED
                || event.getActivityType() == ActivityType.PASSWORD_CHANGED
                || event.getActivityType() == ActivityType.PASSWORD_RESET) {
            accessible = true;
            targetPath = "/profile?tab=security";
        }

        return ActivityResponseDTO.builder()
                .id(event.getId())
                .activityType(event.getActivityType())
                .message(buildMessage(event.getActivityType(), resourceTitle))
                .referenceId(event.getReferenceId())
                .referenceType(event.getReferenceType())
                .resourceTitle(resourceTitle)
                .resourceAccessible(accessible)
                .targetPath(accessible ? targetPath : null)
                .createdAt(event.getCreatedAt())
                .build();
    }

    private String buildMessage(ActivityType type, String title) {
        boolean hasTitle = title != null && !title.isBlank();
        return switch (type) {
            case LISTING_DRAFT_CREATED -> hasTitle
                    ? "Draft created for \"" + title + "\"."
                    : "Your listing draft was created.";
            case LISTING_PUBLISHED -> hasTitle
                    ? "\"" + title + "\" was published."
                    : "Your listing was published.";
            case LISTING_UPDATED -> hasTitle
                    ? "\"" + title + "\" was updated."
                    : "Your listing was updated.";
            case LISTING_PAUSED -> hasTitle
                    ? "\"" + title + "\" was paused."
                    : "Your listing was paused.";
            case LISTING_RESUMED -> hasTitle
                    ? "\"" + title + "\" was resumed."
                    : "Your listing was resumed.";
            case LISTING_OCCUPIED -> hasTitle
                    ? "\"" + title + "\" was marked as occupied."
                    : "Your listing was marked as occupied.";
            case LISTING_EXPIRED -> hasTitle
                    ? "\"" + title + "\" expired."
                    : "Your listing expired.";
            case EMAIL_VERIFIED -> "Your account email was verified.";
            case PASSWORD_CHANGED -> "Your password was changed.";
            case PASSWORD_RESET -> "Your password was reset.";
        };
    }
}
