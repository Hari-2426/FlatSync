package com.flatsync.recentlyviewed.service;

import com.flatsync.recentlyviewed.responsedtos.RecentlyViewedResponseDTO;
import org.springframework.data.domain.Page;

import java.util.List;
import java.util.UUID;

public interface RecentlyViewedListingService {

    void recordView(UUID userId, UUID listingId);

    List<RecentlyViewedResponseDTO> getRecentForDashboard(UUID userId, int limit);

    Page<RecentlyViewedResponseDTO> getRecentPage(UUID userId, int page, int size);

    long countActive(UUID userId);

    void removeOne(UUID userId, UUID listingId);

    void clearAll(UUID userId);
}
