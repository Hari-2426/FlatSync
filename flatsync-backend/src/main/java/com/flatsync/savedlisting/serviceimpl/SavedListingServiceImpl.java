package com.flatsync.savedlisting.serviceimpl;

import com.flatsync.discovery.constants.DiscoveryConstants;
import com.flatsync.discovery.responsedtos.PropertyCardResponseDTO;
import com.flatsync.discovery.responsedtos.PropertySearchResponseDTO;
import com.flatsync.discovery.serviceimpl.PropertyDiscoveryServiceImpl;
import com.flatsync.exception.ResourceNotFoundException;
import com.flatsync.listing.entity.FlatListing;
import com.flatsync.listing.enums.ListingStatus;
import com.flatsync.listing.enums.ListingType;
import com.flatsync.listing.exception.ListingNotFoundException;
import com.flatsync.listing.repository.ListingRepository;
import com.flatsync.savedlisting.entity.SavedListing;
import com.flatsync.savedlisting.repository.SavedListingRepository;
import com.flatsync.savedlisting.responsedtos.SavedListingActionResponseDTO;
import com.flatsync.savedlisting.responsedtos.SavedListingCountResponseDTO;
import com.flatsync.savedlisting.service.SavedListingService;
import com.flatsync.user.entity.User;
import com.flatsync.user.enums.AccountStatus;
import com.flatsync.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SavedListingServiceImpl implements SavedListingService {

    private final SavedListingRepository savedListingRepository;
    private final ListingRepository listingRepository;
    private final UserRepository userRepository;
    private final PropertyDiscoveryServiceImpl discoveryService;

    @Override
    @Transactional
    public SavedListingActionResponseDTO saveListing(UUID userId, UUID listingId) {
        // Strictly allow saving only published, active listings owned by active accounts
        FlatListing listing = listingRepository.findByIdWithOwner(listingId)
                .orElseThrow(() -> new ListingNotFoundException("Listing not found or unavailable."));

        boolean eligible = listing.getStatus() == ListingStatus.ACTIVE
                && listing.getPublishedRevisionId() != null
                && listing.getOwner().getAccountStatus() == AccountStatus.ACTIVE;

        if (!eligible) {
            throw new ListingNotFoundException("Only active published listings can be saved.");
        }

        if (!savedListingRepository.existsByUserIdAndListingId(userId, listingId)) {
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "User account not found."));
            try {
                savedListingRepository.saveAndFlush(SavedListing.builder()
                        .user(user)
                        .listing(listing)
                        .build());
            } catch (DataIntegrityViolationException ignored) {
                // Idempotent handling of concurrent duplicate save requests
            }
        }

        long count = savedListingRepository.countActiveSavedListings(
                userId, ListingStatus.ACTIVE, AccountStatus.ACTIVE);
        return SavedListingActionResponseDTO.builder()
                .listingId(listingId)
                .saved(true)
                .totalSaved(count)
                .build();
    }

    @Override
    @Transactional
    public SavedListingActionResponseDTO unsaveListing(UUID userId, UUID listingId) {
        savedListingRepository.deleteByUserIdAndListingId(userId, listingId);
        savedListingRepository.flush();

        long count = savedListingRepository.countActiveSavedListings(
                userId, ListingStatus.ACTIVE, AccountStatus.ACTIVE);
        return SavedListingActionResponseDTO.builder()
                .listingId(listingId)
                .saved(false)
                .totalSaved(count)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public PropertySearchResponseDTO getSavedListings(
            UUID userId,
            String search,
            ListingType listingType,
            String sort,
            int page,
            int size
    ) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(DiscoveryConstants.MAX_PAGE_SIZE, Math.max(1, size));

        Page<SavedListing> savedPage = savedListingRepository.findActiveSavedByUser(
                userId, PageRequest.of(safePage, safeSize));

        List<FlatListing> listings = savedPage.getContent().stream()
                .map(SavedListing::getListing)
                .toList();

        List<PropertyCardResponseDTO> cards = discoveryService.hydrateCards(userId, listings);

        // Apply optional search & listingType filtering on the user's saved set
        String q = search == null ? "" : search.trim().toLowerCase();
        if (!q.isEmpty() || listingType != null) {
            String alias = DiscoveryConstants.CITY_ALIASES.get(q);
            cards = cards.stream().filter(c -> {
                if (listingType != null && c.getListingType() != listingType) return false;
                if (q.isEmpty()) return true;
                String title = c.getListingTitle() == null ? "" : c.getListingTitle().toLowerCase();
                String city = c.getCity() == null ? "" : c.getCity().toLowerCase();
                String loc = c.getLocality() == null ? "" : c.getLocality().toLowerCase();
                return title.contains(q) || city.contains(q) || loc.contains(q)
                        || (alias != null && city.contains(alias.toLowerCase()));
            }).toList();
        }

        if ("RENT_ASC".equalsIgnoreCase(sort)) {
            cards = cards.stream()
                    .sorted(Comparator.comparing(PropertyCardResponseDTO::getMonthlyRent,
                            Comparator.nullsLast(Comparator.naturalOrder())))
                    .toList();
        } else if ("RENT_DESC".equalsIgnoreCase(sort)) {
            cards = cards.stream()
                    .sorted(Comparator.comparing(PropertyCardResponseDTO::getMonthlyRent,
                            Comparator.nullsLast(Comparator.reverseOrder())))
                    .toList();
        }

        return PropertySearchResponseDTO.builder()
                .items(cards)
                .page(savedPage.getNumber())
                .size(savedPage.getSize())
                .totalElements(savedPage.getTotalElements())
                .totalPages(savedPage.getTotalPages())
                .hasNext(savedPage.hasNext())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public SavedListingCountResponseDTO getSavedCount(UUID userId) {
        long count = savedListingRepository.countActiveSavedListings(
                userId, ListingStatus.ACTIVE, AccountStatus.ACTIVE);
        return SavedListingCountResponseDTO.builder().count(count).build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<UUID> getSavedIds(UUID userId) {
        return savedListingRepository.findActiveSavedListingIds(
                userId, ListingStatus.ACTIVE, AccountStatus.ACTIVE);
    }
}
