package com.flatsync.listing.serviceimpl;

import com.flatsync.activity.enums.ActivityType;
import com.flatsync.activity.service.ActivityService;
import com.flatsync.listing.constants.ListingConstants;
import com.flatsync.listing.entity.FlatListing;
import com.flatsync.listing.entity.FlatListingRevision;
import com.flatsync.listing.entity.ListingRevisionImage;
import com.flatsync.listing.entity.ListingStatusHistory;
import com.flatsync.listing.enums.ListingStatus;
import com.flatsync.listing.exception.ListingNotFoundException;
import com.flatsync.listing.exception.ListingValidationException;
import com.flatsync.listing.exception.ListingVersionConflictException;
import com.flatsync.listing.mapper.ListingMapper;
import com.flatsync.listing.repository.AmenityRepository;
import com.flatsync.listing.repository.ListingRepository;
import com.flatsync.listing.repository.ListingRevisionImageRepository;
import com.flatsync.listing.repository.ListingRevisionRepository;
import com.flatsync.listing.repository.ListingStatusHistoryRepository;
import com.flatsync.listing.requestdtos.PublishListingRequestDTO;
import com.flatsync.listing.requestdtos.UpdateListingStatusRequestDTO;
import com.flatsync.listing.responsedtos.ListingAmenityResponseDTO;
import com.flatsync.listing.responsedtos.ListingCompletionResponseDTO;
import com.flatsync.listing.responsedtos.ListingPreviewResponseDTO;
import com.flatsync.listing.responsedtos.ListingPublicationResponseDTO;
import com.flatsync.listing.responsedtos.ListingSummaryResponseDTO;
import com.flatsync.listing.responsedtos.MyListingsPageResponseDTO;
import com.flatsync.listing.service.ListingDraftService;
import com.flatsync.listing.service.ListingService;
import com.flatsync.listing.validator.ListingPublicationValidator;
import com.flatsync.listing.validator.ListingStatusValidator;
import com.flatsync.notification.constants.NotificationConstants;
import com.flatsync.notification.enums.NotificationCategory;
import com.flatsync.notification.enums.NotificationPriority;
import com.flatsync.notification.enums.NotificationType;
import com.flatsync.notification.event.NotificationEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ListingServiceImpl implements ListingService {

    private final ListingRepository listingRepository;
    private final ListingRevisionRepository revisionRepository;
    private final ListingRevisionImageRepository revisionImageRepository;
    private final AmenityRepository amenityRepository;
    private final ListingStatusHistoryRepository statusHistoryRepository;
    private final ListingDraftService draftService;
    private final ListingPublicationValidator publicationValidator;
    private final ListingStatusValidator statusValidator;
    private final ListingMapper listingMapper;
    private final ActivityService activityService;
    private final ApplicationEventPublisher eventPublisher;

    @Value("${app.listing.validity-days:" + ListingConstants.DEFAULT_VALIDITY_DAYS + "}")
    private int validityDays;

    @Override
    @Transactional(readOnly = true)
    public MyListingsPageResponseDTO getMyListings(
            UUID ownerId,
            ListingStatus status,
            String search,
            String sortBy,
            int page,
            int size
    ) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(50, Math.max(1, size));
        Sort sort = "newest".equalsIgnoreCase(sortBy)
                ? Sort.by(Sort.Direction.DESC, "createdAt")
                : Sort.by(Sort.Direction.DESC, "updatedAt");
        Pageable pageable = PageRequest.of(safePage, safeSize, sort);

        String statusName = status == null ? "" : status.name();
        String searchPattern = (search == null || search.isBlank())
                ? ""
                : "%" + search.trim().toLowerCase() + "%";
        Page<FlatListing> pageResult = listingRepository.searchOwnerListings(
                ownerId, statusName, searchPattern, pageable);

        List<FlatListing> listings = pageResult.getContent();
        List<UUID> revIds = listings.stream()
                .map(l -> l.getDraftRevisionId() != null ? l.getDraftRevisionId() : l.getPublishedRevisionId())
                .filter(Objects::nonNull)
                .toList();

        Map<UUID, FlatListingRevision> revMap = new HashMap<>();
        Map<UUID, String> coverMap = new HashMap<>();
        Map<UUID, List<ListingRevisionImage>> imagesByRev = new HashMap<>();
        if (!revIds.isEmpty()) {
            revisionRepository.findSummariesByIds(revIds).forEach(r -> revMap.put(r.getId(), r));
            // Single batch query avoids N+1 round-trips when calculating completion & cover image
            for (ListingRevisionImage ri : revisionImageRepository.findAllByRevisionIdInWithImage(revIds)) {
                imagesByRev.computeIfAbsent(ri.getRevisionId(), k -> new java.util.ArrayList<>()).add(ri);
                if (ri.isCover()) {
                    coverMap.put(ri.getRevisionId(),
                            listingMapper.buildImageUrl(ri.getImage().getListing().getId(), ri.getImage().getId()));
                }
            }
        }

        List<ListingSummaryResponseDTO> items = listings.stream().map(listing -> {
            UUID revId = listing.getDraftRevisionId() != null ? listing.getDraftRevisionId() : listing.getPublishedRevisionId();
            FlatListingRevision rev = revId == null ? null : revMap.get(revId);
            int pct = 0;
            if (rev != null) {
                List<ListingRevisionImage> imgs = imagesByRev.getOrDefault(rev.getId(), List.of());
                pct = publicationValidator.evaluate(rev, imgs).getPercentage();
            }
            return ListingSummaryResponseDTO.builder()
                    .listingId(listing.getId())
                    .status(listing.getStatus())
                    .hasPendingDraftEdits(listing.getPublishedRevisionId() != null && listing.getDraftRevisionId() != null)
                    .listingTitle(rev == null ? null : rev.getListingTitle())
                    .listingType(rev == null ? null : rev.getListingType())
                    .bhkConfiguration(rev == null ? null : rev.getBhkConfiguration())
                    .city(rev != null && rev.getLocation() != null ? rev.getLocation().getCity() : null)
                    .locality(rev != null && rev.getLocation() != null ? rev.getLocation().getLocality() : null)
                    .monthlyRent(rev != null && rev.getPricing() != null ? rev.getPricing().getMonthlyRent() : null)
                    .pricingBasis(rev != null && rev.getPricing() != null ? rev.getPricing().getPricingBasis() : null)
                    .availableImmediately(rev == null || rev.isAvailableImmediately())
                    .availableFrom(rev == null ? null : rev.getAvailableFrom())
                    .coverImageUrl(revId == null ? null : coverMap.get(revId))
                    .lastVisitedStep(rev == null || rev.getLastVisitedStep() == null
                            ? null : rev.getLastVisitedStep().toCanonicalFiveStep())
                    .completionPercentage(pct)
                    .publishedAt(listing.getPublishedAt())
                    .expiresAt(listing.getExpiresAt())
                    .updatedAt(listing.getUpdatedAt())
                    .build();
        }).toList();

        // Real status counts for category tabs
        Map<String, Long> counts = new LinkedHashMap<>();
        counts.put("ALL", 0L);
        counts.put("ACTIVE", 0L);
        counts.put("DRAFT", 0L);
        counts.put("PAUSED", 0L);
        counts.put("OCCUPIED", 0L);
        counts.put("EXPIRED", 0L);
        long total = 0L;
        for (Object[] row : listingRepository.countByOwnerGroupedByStatus(ownerId)) {
            ListingStatus st = (ListingStatus) row[0];
            Long c = (Long) row[1];
            counts.put(st.name(), c);
            total += c;
        }
        counts.put("ALL", total);

        return MyListingsPageResponseDTO.builder()
                .items(items)
                .page(pageResult.getNumber())
                .size(pageResult.getSize())
                .totalElements(pageResult.getTotalElements())
                .totalPages(pageResult.getTotalPages())
                .statusCounts(counts)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public ListingPreviewResponseDTO getOwnerPreview(UUID ownerId, UUID listingId, boolean preferDraft) {
        FlatListing listing = draftService.getOwnedListingOrThrow(ownerId, listingId);
        UUID revId;
        boolean isDraftPreview;
        if (preferDraft && listing.getDraftRevisionId() != null) {
            revId = listing.getDraftRevisionId();
            isDraftPreview = true;
        } else if (listing.getPublishedRevisionId() != null) {
            revId = listing.getPublishedRevisionId();
            isDraftPreview = false;
        } else {
            revId = listing.getDraftRevisionId();
            isDraftPreview = true;
        }
        if (revId == null) {
            throw new ListingNotFoundException("Listing content not found.");
        }
        FlatListingRevision rev = revisionRepository.findFullById(revId)
                .orElseThrow(() -> new ListingNotFoundException("Listing revision not found."));
        List<ListingRevisionImage> images = revisionImageRepository.findAllByRevisionIdWithImage(rev.getId());
        ListingCompletionResponseDTO completion = publicationValidator.evaluate(rev, images);
        return listingMapper.toPreviewResponse(listing, rev, images, completion, isDraftPreview);
    }

    @Override
    @Transactional
    public ListingPublicationResponseDTO publishListing(
            UUID ownerId, UUID listingId, PublishListingRequestDTO request) {
        FlatListing listing = draftService.getOwnedListingOrThrow(ownerId, listingId);

        // Idempotent handling when already published with no pending draft revision
        if (listing.getDraftRevisionId() == null && listing.getPublishedRevisionId() != null
                && listing.getStatus() == ListingStatus.ACTIVE) {
            return ListingPublicationResponseDTO.builder()
                    .listingId(listing.getId())
                    .publishedRevisionId(listing.getPublishedRevisionId())
                    .status(listing.getStatus())
                    .publishedAt(listing.getPublishedAt())
                    .expiresAt(listing.getExpiresAt())
                    .updatedExistingListing(false)
                    .build();
        }

        UUID revId = listing.getDraftRevisionId() != null ? listing.getDraftRevisionId() : listing.getPublishedRevisionId();
        FlatListingRevision rev = revisionRepository.findFullById(revId)
                .orElseThrow(() -> new ListingNotFoundException("No revision found to publish."));

        if (request.getVersion() != null && !request.getVersion().equals(rev.getVersion())) {
            throw new ListingVersionConflictException(
                    "This listing was updated in another tab. Please reload before publishing.");
        }

        List<ListingRevisionImage> images = revisionImageRepository.findAllByRevisionIdWithImage(rev.getId());
        ListingCompletionResponseDTO completion = publicationValidator.evaluate(rev, images);
        if (!completion.isReadyToPublish()) {
            Map<String, String> flatErrors = new LinkedHashMap<>();
            completion.getStepErrors().forEach((step, list) -> {
                if (!list.isEmpty()) {
                    flatErrors.put(step, String.join(" ", list));
                }
            });
            throw new ListingValidationException(
                    "LISTING_INCOMPLETE",
                    "Please complete all required listing sections before publishing.",
                    flatErrors
            );
        }

        boolean wasAlreadyPublished = listing.getPublishedRevisionId() != null;
        ListingStatus prevStatus = listing.getStatus();
        Instant now = Instant.now();

        if (rev.getListingTitle() == null || rev.getListingTitle().isBlank()) {
            rev.setListingTitle(publicationValidator.generateDefaultTitle(rev));
            rev.setTitleAutoGenerated(true);
        }
        if (rev.getListingType() == com.flatsync.listing.enums.ListingType.ENTIRE_FLAT
                && (rev.getVacancies() == null || rev.getVacancies() <= 0)) {
            rev.setVacancies(1);
        }
        rev.setTermsConfirmed(true);
        revisionRepository.saveAndFlush(rev);

        statusValidator.validateTransition(prevStatus, ListingStatus.ACTIVE);

        listing.setPublishedRevisionId(rev.getId());
        listing.setDraftRevisionId(null);
        listing.setStatus(ListingStatus.ACTIVE);
        if (listing.getPublishedAt() == null) {
            listing.setPublishedAt(now);
        }
        listing.setPausedAt(null);
        listing.setOccupiedAt(null);
        listing.setExpiresAt(now.plus(Duration.ofDays(validityDays)));
        listing = listingRepository.saveAndFlush(listing);

        if (prevStatus != ListingStatus.ACTIVE) {
            statusHistoryRepository.save(ListingStatusHistory.builder()
                    .listing(listing)
                    .previousStatus(prevStatus)
                    .newStatus(ListingStatus.ACTIVE)
                    .changedBy(listing.getOwner())
                    .build());
        }

        ActivityType publishType = wasAlreadyPublished
                ? (prevStatus == ListingStatus.PAUSED ? ActivityType.LISTING_RESUMED : ActivityType.LISTING_UPDATED)
                : ActivityType.LISTING_PUBLISHED;
        activityService.recordActivity(ownerId, publishType, listing.getId(), "LISTING");

        if (!wasAlreadyPublished) {
            eventPublisher.publishEvent(NotificationEvent.builder()
                    .recipientId(ownerId)
                    .actorId(ownerId)
                    .type(NotificationType.LISTING_PUBLISHED)
                    .category(NotificationCategory.PROPERTIES)
                    .priority(NotificationPriority.NORMAL)
                    .title("Listing published")
                    .message("Your flat listing is now live.")
                    .referenceType(NotificationConstants.REF_LISTING)
                    .referenceId(listing.getId())
                    .metadata(rev.getListingTitle() != null ? Map.of("listingTitle", rev.getListingTitle()) : Map.of())
                    .deduplicationKey("listing_pub:" + listing.getId() + ":" + rev.getId())
                    .build());
        }

        log.info("Listing published listingId={} revId={} updatedExisting={}",
                listing.getId(), rev.getId(), wasAlreadyPublished);

        return ListingPublicationResponseDTO.builder()
                .listingId(listing.getId())
                .publishedRevisionId(rev.getId())
                .status(listing.getStatus())
                .publishedAt(listing.getPublishedAt())
                .expiresAt(listing.getExpiresAt())
                .updatedExistingListing(wasAlreadyPublished)
                .build();
    }

    @Override
    @Transactional
    public ListingPreviewResponseDTO updateListingStatus(
            UUID ownerId, UUID listingId, UpdateListingStatusRequestDTO request) {
        FlatListing listing = draftService.getOwnedListingOrThrow(ownerId, listingId);
        ListingStatus from = listing.getStatus();
        ListingStatus to = request.getStatus();

        statusValidator.validateTransition(from, to);

        Instant now = Instant.now();
        if (to == ListingStatus.ACTIVE) {
            // Require valid published revision before transitioning to ACTIVE
            UUID revId = listing.getPublishedRevisionId() != null
                    ? listing.getPublishedRevisionId() : listing.getDraftRevisionId();
            FlatListingRevision rev = revisionRepository.findFullById(revId)
                    .orElseThrow(() -> new ListingNotFoundException("Listing revision not found."));
            List<ListingRevisionImage> images = revisionImageRepository.findAllByRevisionIdWithImage(rev.getId());
            ListingCompletionResponseDTO comp = publicationValidator.evaluate(rev, images);
            if (!comp.isReadyToPublish()) {
                Map<String, String> flatErrors = new LinkedHashMap<>();
                comp.getStepErrors().forEach((s, errs) -> {
                    if (!errs.isEmpty()) flatErrors.put(s, String.join(" ", errs));
                });
                throw new ListingValidationException("LISTING_INCOMPLETE",
                        "Complete all required fields before activating this listing.", flatErrors);
            }
            if (listing.getPublishedRevisionId() == null) {
                listing.setPublishedRevisionId(rev.getId());
                listing.setDraftRevisionId(null);
            }
            if (listing.getPublishedAt() == null) {
                listing.setPublishedAt(now);
            }
            listing.setExpiresAt(now.plus(Duration.ofDays(validityDays)));
            listing.setPausedAt(null);
            listing.setOccupiedAt(null);
        } else if (to == ListingStatus.PAUSED) {
            listing.setPausedAt(now);
        } else if (to == ListingStatus.OCCUPIED) {
            listing.setOccupiedAt(now);
        } else if (to == ListingStatus.REMOVED) {
            listing.setRemovedAt(now);
        }

        listing.setStatus(to);
        listingRepository.saveAndFlush(listing);

        if (from != to) {
            statusHistoryRepository.save(ListingStatusHistory.builder()
                    .listing(listing)
                    .previousStatus(from)
                    .newStatus(to)
                    .changedBy(listing.getOwner())
                    .build());
            ActivityType mapped = switch (to) {
                case ACTIVE -> from == ListingStatus.PAUSED ? ActivityType.LISTING_RESUMED : ActivityType.LISTING_PUBLISHED;
                case PAUSED -> ActivityType.LISTING_PAUSED;
                case OCCUPIED -> ActivityType.LISTING_OCCUPIED;
                case EXPIRED -> ActivityType.LISTING_EXPIRED;
                default -> null;
            };
            if (mapped != null) {
                activityService.recordActivity(ownerId, mapped, listing.getId(), "LISTING");
            }
            NotificationType nType = switch (to) {
                case PAUSED -> NotificationType.LISTING_PAUSED;
                case OCCUPIED -> NotificationType.LISTING_OCCUPIED;
                case EXPIRED -> NotificationType.LISTING_EXPIRED;
                default -> null;
            };
            if (nType != null) {
                String nTitle = switch (nType) {
                    case LISTING_PAUSED -> "Listing paused";
                    case LISTING_OCCUPIED -> "Listing marked occupied";
                    case LISTING_EXPIRED -> "Listing expired";
                    default -> "Listing updated";
                };
                String nMsg = switch (nType) {
                    case LISTING_PAUSED -> "Your listing has been paused.";
                    case LISTING_OCCUPIED -> "Your property has been marked as occupied.";
                    case LISTING_EXPIRED -> "Your listing has expired.";
                    default -> "Your listing status was updated.";
                };
                eventPublisher.publishEvent(NotificationEvent.builder()
                        .recipientId(ownerId)
                        .actorId(ownerId)
                        .type(nType)
                        .category(NotificationCategory.PROPERTIES)
                        .priority(nType == NotificationType.LISTING_EXPIRED ? NotificationPriority.HIGH : NotificationPriority.NORMAL)
                        .title(nTitle)
                        .message(nMsg)
                        .referenceType(NotificationConstants.REF_LISTING)
                        .referenceId(listing.getId())
                        .deduplicationKey("listing_" + to.name().toLowerCase() + ":" + listing.getId() + ":" + now.getEpochSecond())
                        .build());
            }
        }

        if (to == ListingStatus.REMOVED) {
            return null;
        }
        return getOwnerPreview(ownerId, listingId, false);
    }

    @Override
    @Transactional
    public void removeListing(UUID ownerId, UUID listingId) {
        updateListingStatus(ownerId, listingId,
                UpdateListingStatusRequestDTO.builder().status(ListingStatus.REMOVED).build());
    }

    @Override
    @Transactional(readOnly = true)
    public List<ListingAmenityResponseDTO> getAmenitiesCatalog() {
        return amenityRepository.findAllByActiveTrueOrderByCategoryAscDisplayOrderAsc()
                .stream()
                .map(listingMapper::toAmenityDTO)
                .toList();
    }
}
