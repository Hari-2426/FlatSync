package com.flatsync.admin.propertymanagement.controller;

import com.flatsync.admin.audit.enums.AuditOutcome;
import com.flatsync.admin.audit.service.AdminAuditService;
import com.flatsync.admin.moderation.entity.ModerationAction;
import com.flatsync.admin.moderation.repository.ModerationActionRepository;
import com.flatsync.admin.propertymanagement.responsedtos.AdminPropertyDTO;
import com.flatsync.admin.usermanagement.requestdtos.ModerationReasonRequestDTO;
import com.flatsync.common.responsedtos.ApiResponseDTO;
import com.flatsync.exception.ResourceNotFoundException;
import com.flatsync.listing.entity.FlatListing;
import com.flatsync.listing.entity.FlatListingRevision;
import com.flatsync.listing.entity.ListingRevisionImage;
import com.flatsync.listing.repository.ListingRepository;
import com.flatsync.listing.repository.ListingRevisionImageRepository;
import com.flatsync.listing.repository.ListingRevisionRepository;
import com.flatsync.moderation.repository.UserReportRepository;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/properties")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
@Tag(name = "Admin — Property Moderation", description = "Inspect listings and apply separate moderation restrictions without breaking listing lifecycle")
@SecurityRequirement(name = "bearerAuth")
public class AdminPropertyManagementController {

    private final ListingRepository listingRepository;
    private final ListingRevisionRepository revisionRepository;
    private final ListingRevisionImageRepository revisionImageRepository;
    private final UserReportRepository reportRepository;
    private final ModerationActionRepository moderationActionRepository;
    private final AdminAuditService auditService;

    @GetMapping
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponseDTO<Page<AdminPropertyDTO>>> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String moderationStatus,
            @RequestParam(required = false) Boolean reportedOnly,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size
    ) {
        String q = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
        String cityF = (city == null || city.isBlank() || "ALL".equalsIgnoreCase(city)) ? null : city.trim().toLowerCase(Locale.ROOT);
        String stF = (status == null || status.isBlank() || "ALL".equalsIgnoreCase(status)) ? null : status.trim().toUpperCase(Locale.ROOT);
        String modF = (moderationStatus == null || moderationStatus.isBlank() || "ALL".equalsIgnoreCase(moderationStatus)) ? null : moderationStatus.trim().toUpperCase(Locale.ROOT);

        List<FlatListing> all = listingRepository.findAll();
        List<UUID> revIds = all.stream()
                .map(l -> l.getPublishedRevisionId() != null ? l.getPublishedRevisionId() : l.getDraftRevisionId())
                .filter(Objects::nonNull).distinct().toList();
        Map<UUID, FlatListingRevision> revs = new HashMap<>();
        if (!revIds.isEmpty()) revisionRepository.findSummariesByIds(revIds).forEach(r -> revs.put(r.getId(), r));

        Map<UUID, Long> reportCounts = new HashMap<>();
        reportRepository.findAll().forEach(r -> {
            if ("PROPERTY_LISTING".equals(r.getTargetType()) && r.getTargetId() != null) {
                reportCounts.merge(r.getTargetId(), 1L, Long::sum);
            }
        });

        List<AdminPropertyDTO> filtered = all.stream()
                .map(l -> toDto(l, revs.get(l.getPublishedRevisionId() != null ? l.getPublishedRevisionId() : l.getDraftRevisionId()),
                        reportCounts.getOrDefault(l.getId(), 0L), false))
                .filter(d -> stF == null || stF.equals(d.getStatus()))
                .filter(d -> modF == null || modF.equals(d.getModerationStatus()))
                .filter(d -> cityF == null || (d.getCity() != null && d.getCity().toLowerCase(Locale.ROOT).contains(cityF)))
                .filter(d -> !Boolean.TRUE.equals(reportedOnly) || d.getReportCount() > 0)
                .filter(d -> q.isEmpty()
                        || (d.getTitle() != null && d.getTitle().toLowerCase(Locale.ROOT).contains(q))
                        || (d.getOwnerName() != null && d.getOwnerName().toLowerCase(Locale.ROOT).contains(q))
                        || (d.getLocality() != null && d.getLocality().toLowerCase(Locale.ROOT).contains(q)))
                .sorted(Comparator.comparing(AdminPropertyDTO::getPublishedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();

        int safeSize = Math.min(100, Math.max(1, size));
        int from = Math.min(page * safeSize, filtered.size());
        int to = Math.min(from + safeSize, filtered.size());
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore().cachePrivate())
                .body(ApiResponseDTO.ok("Properties fetched", new PageImpl<>(filtered.subList(from, to), PageRequest.of(Math.max(0, page), safeSize), filtered.size())));
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponseDTO<AdminPropertyDTO>> get(@PathVariable UUID id) {
        FlatListing l = listingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("LISTING_NOT_FOUND", "Property listing not found."));
        UUID revId = l.getPublishedRevisionId() != null ? l.getPublishedRevisionId() : l.getDraftRevisionId();
        FlatListingRevision rev = revId != null ? revisionRepository.findFullById(revId).orElse(null) : null;
        long reports = reportRepository.findAll().stream()
                .filter(r -> "PROPERTY_LISTING".equals(r.getTargetType()) && id.equals(r.getTargetId())).count();
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore().cachePrivate())
                .body(ApiResponseDTO.ok("Property fetched", toDto(l, rev, reports, true)));
    }

    @PostMapping("/{id}/hide")
    @Transactional
    public ResponseEntity<ApiResponseDTO<AdminPropertyDTO>> hide(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @Valid @RequestBody ModerationReasonRequestDTO request
    ) {
        return applyModeration(UUID.fromString(jwt.getSubject()), id, "HIDDEN", "LISTING_HIDDEN", request);
    }

    @PostMapping("/{id}/restore")
    @Transactional
    public ResponseEntity<ApiResponseDTO<AdminPropertyDTO>> restore(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @Valid @RequestBody ModerationReasonRequestDTO request
    ) {
        return applyModeration(UUID.fromString(jwt.getSubject()), id, "CLEAR", "LISTING_RESTORED", request);
    }

    @PostMapping("/{id}/remove")
    @Transactional
    public ResponseEntity<ApiResponseDTO<AdminPropertyDTO>> remove(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @Valid @RequestBody ModerationReasonRequestDTO request
    ) {
        return applyModeration(UUID.fromString(jwt.getSubject()), id, "REMOVED", "LISTING_REMOVED", request);
    }

    private ResponseEntity<ApiResponseDTO<AdminPropertyDTO>> applyModeration(
            UUID adminId, UUID listingId, String nextModStatus, String actionType, ModerationReasonRequestDTO req
    ) {
        FlatListing l = listingRepository.findById(listingId)
                .orElseThrow(() -> new ResourceNotFoundException("LISTING_NOT_FOUND", "Property listing not found."));
        String prev = l.getModerationStatus();
        Instant now = Instant.now();
        l.setModerationStatus(nextModStatus);
        l.setModerationReason("CLEAR".equals(nextModStatus) ? null : req.getReason().trim());
        l.setModeratedAt(now);
        l.setModeratedBy(adminId);
        listingRepository.save(l);

        moderationActionRepository.save(ModerationAction.builder()
                .administratorId(adminId)
                .targetType("PROPERTY_LISTING")
                .targetId(listingId)
                .actionType(actionType)
                .reason(req.getReason().trim())
                .internalNote(req.getInternalNote())
                .status("ACTIVE")
                .build());

        auditService.record(adminId, actionType, "PROPERTY_LISTING", listingId,
                Map.of("moderationStatus", prev), Map.of("moderationStatus", nextModStatus),
                req.getReason(), AuditOutcome.SUCCESS);
        return get(listingId);
    }

    private AdminPropertyDTO toDto(FlatListing l, FlatListingRevision rev, long reports, boolean includeDetails) {
        String cover = null;
        List<String> images = List.of();
        List<String> amenities = List.of();
        if (rev != null) {
            List<ListingRevisionImage> revImgs = revisionImageRepository.findAllByRevisionIdWithImage(rev.getId());
            if (!revImgs.isEmpty()) {
                cover = "/api/v1/listings/" + l.getId() + "/images/" + revImgs.get(0).getImage().getId();
                if (includeDetails) {
                    images = revImgs.stream().map(ri -> "/api/v1/listings/" + l.getId() + "/images/" + ri.getImage().getId()).toList();
                }
            }
            if (includeDetails && rev.getAmenities() != null) {
                amenities = rev.getAmenities().stream().map(a -> a.getDisplayName()).toList();
            }
        }
        return AdminPropertyDTO.builder()
                .id(l.getId())
                .title(rev != null ? rev.getListingTitle() : "Untitled listing")
                .description(includeDetails && rev != null ? rev.getDescription() : null)
                .ownerId(l.getOwner().getId())
                .ownerName(l.getOwner().getFullName())
                .city(rev != null && rev.getLocation() != null ? rev.getLocation().getCity() : null)
                .locality(rev != null && rev.getLocation() != null ? rev.getLocation().getLocality() : null)
                .listingType(rev != null && rev.getListingType() != null ? rev.getListingType().name() : null)
                .propertyType(rev != null && rev.getPropertyType() != null ? rev.getPropertyType().name() : null)
                .bhkConfiguration(rev != null && rev.getBhkConfiguration() != null ? rev.getBhkConfiguration().name() : null)
                .furnishingStatus(rev != null && rev.getFurnishingStatus() != null ? rev.getFurnishingStatus().name() : null)
                .monthlyRent(rev != null && rev.getPricing() != null ? rev.getPricing().getMonthlyRent() : null)
                .securityDeposit(includeDetails && rev != null && rev.getPricing() != null ? rev.getPricing().getSecurityDeposit() : null)
                .status(l.getStatus().name())
                .moderationStatus(l.getModerationStatus())
                .moderationReason(l.getModerationReason())
                .moderatedAt(l.getModeratedAt())
                .publishedAt(l.getPublishedAt())
                .coverImageUrl(cover)
                .imageUrls(images)
                .amenities(amenities)
                .reportCount(reports)
                .build();
    }
}
