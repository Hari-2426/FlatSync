package com.flatsync.recentlyviewed.serviceimpl;

import com.flatsync.listing.entity.FlatListing;
import com.flatsync.listing.entity.FlatListingRevision;
import com.flatsync.listing.entity.ListingRevisionImage;
import com.flatsync.listing.enums.ListingStatus;
import com.flatsync.listing.mapper.ListingMapper;
import com.flatsync.listing.repository.ListingRepository;
import com.flatsync.listing.repository.ListingRevisionImageRepository;
import com.flatsync.listing.repository.ListingRevisionRepository;
import com.flatsync.recentlyviewed.entity.RecentlyViewedListing;
import com.flatsync.recentlyviewed.repository.RecentlyViewedListingRepository;
import com.flatsync.recentlyviewed.responsedtos.RecentlyViewedResponseDTO;
import com.flatsync.recentlyviewed.service.RecentlyViewedListingService;
import com.flatsync.savedlisting.repository.SavedListingRepository;
import com.flatsync.user.enums.AccountStatus;
import com.flatsync.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RecentlyViewedListingServiceImpl implements RecentlyViewedListingService {

    public static final int MAX_HISTORY_PER_USER = 20;

    private final RecentlyViewedListingRepository recentRepository;
    private final ListingRepository listingRepository;
    private final ListingRevisionRepository revisionRepository;
    private final ListingRevisionImageRepository revisionImageRepository;
    private final SavedListingRepository savedListingRepository;
    private final UserRepository userRepository;
    private final ListingMapper listingMapper;

    @Override
    @Transactional
    public void recordView(UUID userId, UUID listingId) {
        if (userId == null || listingId == null) return;

        FlatListing listing = listingRepository.findById(listingId).orElse(null);
        if (listing == null) return;

        // Strict eligibility: active published listing, active owner, NOT user's own listing
        boolean eligible = listing.getStatus() == ListingStatus.ACTIVE
                && listing.getPublishedRevisionId() != null
                && listing.getOwner() != null
                && listing.getOwner().getAccountStatus() == AccountStatus.ACTIVE
                && !listing.getOwner().getId().equals(userId);
        if (!eligible) return;

        // Serialize per-user history pruning with row lock to keep max=20 atomic under concurrent requests
        userRepository.findByIdForUpdate(userId);

        recentRepository.upsertView(UUID.randomUUID(), userId, listingId);
        recentRepository.pruneOverflow(userId, MAX_HISTORY_PER_USER);
    }

    @Override
    @Transactional(readOnly = true)
    public List<RecentlyViewedResponseDTO> getRecentForDashboard(UUID userId, int limit) {
        int safeLimit = Math.min(MAX_HISTORY_PER_USER, Math.max(1, limit));
        return getRecentPage(userId, 0, safeLimit).getContent();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<RecentlyViewedResponseDTO> getRecentPage(UUID userId, int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(MAX_HISTORY_PER_USER, Math.max(1, size));
        PageRequest pageable = PageRequest.of(safePage, safeSize);

        Page<RecentlyViewedListing> pageResult =
                recentRepository.findActiveByUserIdOrderByLastViewedAtDesc(userId, pageable);
        List<RecentlyViewedListing> rows = pageResult.getContent();
        if (rows.isEmpty()) {
            return new PageImpl<>(List.of(), pageable, pageResult.getTotalElements());
        }

        List<UUID> revIds = rows.stream()
                .map(r -> r.getListing().getPublishedRevisionId())
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        List<UUID> listingIds = rows.stream()
                .map(r -> r.getListing().getId())
                .toList();

        Map<UUID, FlatListingRevision> revMap = new HashMap<>();
        if (!revIds.isEmpty()) {
            revisionRepository.findSummariesByIds(revIds).forEach(r -> revMap.put(r.getId(), r));
        }

        Map<UUID, String> coverMap = new HashMap<>();
        if (!revIds.isEmpty()) {
            for (ListingRevisionImage ri : revisionImageRepository.findAllByRevisionIdInWithImage(revIds)) {
                if (ri.isCover() || !coverMap.containsKey(ri.getRevisionId())) {
                    coverMap.put(
                            ri.getRevisionId(),
                            listingMapper.buildImageUrl(ri.getImage().getListing().getId(), ri.getImage().getId())
                    );
                }
            }
        }

        Set<UUID> savedIds = listingIds.isEmpty()
                ? Set.of()
                : savedListingRepository.findSavedListingIdsIn(userId, listingIds);

        List<RecentlyViewedResponseDTO> out = new ArrayList<>(rows.size());
        for (RecentlyViewedListing rv : rows) {
            FlatListing l = rv.getListing();
            FlatListingRevision rev = revMap.get(l.getPublishedRevisionId());
            if (rev == null) continue;
            out.add(RecentlyViewedResponseDTO.builder()
                    .listingId(l.getId())
                    .listingTitle(rev.getListingTitle())
                    .city(rev.getLocation() != null ? rev.getLocation().getCity() : null)
                    .locality(rev.getLocation() != null ? rev.getLocation().getLocality() : null)
                    .listingType(rev.getListingType())
                    .bhkConfiguration(rev.getBhkConfiguration())
                    .monthlyRent(rev.getPricing() != null ? rev.getPricing().getMonthlyRent() : null)
                    .pricingBasis(rev.getPricing() != null ? rev.getPricing().getPricingBasis() : null)
                    .coverImageUrl(coverMap.get(rev.getId()))
                    .saved(savedIds.contains(l.getId()))
                    .firstViewedAt(rv.getFirstViewedAt())
                    .lastViewedAt(rv.getLastViewedAt())
                    .build());
        }

        return new PageImpl<>(out, pageable, pageResult.getTotalElements());
    }

    @Override
    @Transactional(readOnly = true)
    public long countActive(UUID userId) {
        return recentRepository.countActiveByUserId(userId);
    }

    @Override
    @Transactional
    public void removeOne(UUID userId, UUID listingId) {
        recentRepository.deleteByUserIdAndListingId(userId, listingId);
    }

    @Override
    @Transactional
    public void clearAll(UUID userId) {
        recentRepository.deleteAllByUserId(userId);
    }
}
