package com.flatsync.discovery.serviceimpl;

import com.flatsync.discovery.constants.DiscoveryConstants;
import com.flatsync.discovery.enums.PropertySortType;
import com.flatsync.discovery.mapper.PropertyDiscoveryMapper;
import com.flatsync.discovery.repository.PropertyDiscoveryRepository;
import com.flatsync.discovery.requestdtos.PropertyFilterRequestDTO;
import com.flatsync.discovery.responsedtos.PropertyCardResponseDTO;
import com.flatsync.discovery.responsedtos.PropertyDetailsResponseDTO;
import com.flatsync.discovery.responsedtos.PropertySearchResponseDTO;
import com.flatsync.discovery.responsedtos.PropertySuggestionResponseDTO;
import com.flatsync.discovery.service.PropertyDiscoveryService;
import com.flatsync.discovery.specification.PropertySpecification;
import com.flatsync.discovery.validator.PropertySearchValidator;
import com.flatsync.listing.entity.FlatListing;
import com.flatsync.listing.entity.FlatListingRevision;
import com.flatsync.listing.entity.ListingRevisionImage;
import com.flatsync.listing.enums.ListingStatus;
import com.flatsync.listing.exception.ListingNotFoundException;
import com.flatsync.listing.repository.ListingRevisionImageRepository;
import com.flatsync.listing.repository.ListingRevisionRepository;
import com.flatsync.location.entity.City;
import com.flatsync.location.service.LocationService;
import com.flatsync.preference.entity.DiscoveryPreference;
import com.flatsync.preference.repository.DiscoveryPreferenceRepository;
import com.flatsync.profile.entity.UserProfile;
import com.flatsync.profile.repository.UserProfileRepository;
import com.flatsync.savedlisting.repository.SavedListingRepository;
import com.flatsync.user.enums.AccountStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PropertyDiscoveryServiceImpl implements PropertyDiscoveryService {

    private final PropertyDiscoveryRepository discoveryRepository;
    private final ListingRevisionRepository revisionRepository;
    private final ListingRevisionImageRepository revisionImageRepository;
    private final SavedListingRepository savedListingRepository;
    private final DiscoveryPreferenceRepository discoveryPreferenceRepository;
    private final UserProfileRepository userProfileRepository;
    private final PropertySearchValidator searchValidator;
    private final PropertyDiscoveryMapper discoveryMapper;
    private final LocationService locationService;

    @Override
    @Transactional(readOnly = true)
    public PropertySearchResponseDTO searchFlats(UUID viewerId, PropertyFilterRequestDTO filter) {
        PropertyFilterRequestDTO safeFilter = filter != null ? filter : new PropertyFilterRequestDTO();
        searchValidator.validateAndNormalize(safeFilter);

        // Canonicalize city against authoritative Indian cities table (handles aliases like Bangalore -> Bengaluru)
        if (safeFilter.getCity() != null && !safeFilter.getCity().isBlank()) {
            Optional<City> exactCity = locationService.resolveExactCity(safeFilter.getCity());
            exactCity.ifPresent(c -> safeFilter.setCity(c.getCanonicalName()));
        }

        // Defensively resolve exact recognized city keywords when city isn't set or duplicates the active city
        if (safeFilter.getSearch() != null && !safeFilter.getSearch().isBlank()) {
            Optional<City> keywordCity = locationService.resolveExactCity(safeFilter.getSearch());
            if (keywordCity.isPresent()) {
                String canonical = keywordCity.get().getCanonicalName();
                if (safeFilter.getCity() == null || safeFilter.getCity().isBlank()) {
                    safeFilter.setCity(canonical);
                    safeFilter.setSearch(null);
                } else if (safeFilter.getCity().equalsIgnoreCase(canonical)) {
                    safeFilter.setSearch(null);
                }
            }
        }

        PropertySortType sort = safeFilter.getSort() != null ? safeFilter.getSort() : PropertySortType.RECOMMENDED;
        DiscoveryPreference prefForRanking = (sort == PropertySortType.RECOMMENDED && viewerId != null)
                ? discoveryPreferenceRepository.findByUserIdWithLocalities(viewerId).orElse(null)
                : null;

        Specification<FlatListing> spec = PropertySpecification.buildDiscoverySpec(safeFilter, prefForRanking);
        PageRequest pageable = PageRequest.of(safeFilter.getPage(), safeFilter.getSize());
        Page<FlatListing> pageResult = discoveryRepository.findAll(spec, pageable);

        List<FlatListing> listings = pageResult.getContent();
        List<PropertyCardResponseDTO> cards = hydrateCards(viewerId, listings);

        String emptyReason = "NONE";
        Long cityListingCount = null;
        if (pageResult.getTotalElements() == 0) {
            boolean hasKeyword = safeFilter.getSearch() != null && !safeFilter.getSearch().isBlank();
            boolean hasNonLocation = hasNonLocationFilters(safeFilter);
            if (safeFilter.getCity() != null && !safeFilter.getCity().isBlank()) {
                long cityCount = discoveryRepository.count(PropertySpecification.buildActiveCountSpec(safeFilter.getCity()));
                cityListingCount = cityCount;
                if (cityCount == 0) {
                    emptyReason = "NO_LISTINGS_IN_CITY";
                } else if (hasKeyword && !hasNonLocation) {
                    emptyReason = "NO_KEYWORD_MATCH";
                } else {
                    emptyReason = "FILTERS_TOO_RESTRICTIVE";
                }
            } else {
                long totalActive = discoveryRepository.count(PropertySpecification.buildActiveCountSpec(null));
                cityListingCount = totalActive;
                if (totalActive == 0) {
                    emptyReason = "NO_LISTINGS_ANYWHERE";
                } else if (hasKeyword && !hasNonLocation) {
                    emptyReason = "NO_KEYWORD_MATCH";
                } else {
                    emptyReason = "FILTERS_TOO_RESTRICTIVE";
                }
            }
        }

        List<String> availableCities = discoveryRepository.findDistinctActiveCities();

        return PropertySearchResponseDTO.builder()
                .items(cards)
                .page(pageResult.getNumber())
                .size(pageResult.getSize())
                .totalElements(pageResult.getTotalElements())
                .totalPages(pageResult.getTotalPages())
                .hasNext(pageResult.hasNext())
                .appliedCity(safeFilter.getCity())
                .availableCities(availableCities)
                .emptyReason(emptyReason)
                .cityListingCount(cityListingCount)
                .build();
    }

    private boolean hasNonLocationFilters(PropertyFilterRequestDTO f) {
        return f.getListingType() != null
                || (f.getLocalities() != null && !f.getLocalities().isEmpty())
                || (f.getPropertyTypes() != null && !f.getPropertyTypes().isEmpty())
                || (f.getConfigurations() != null && !f.getConfigurations().isEmpty())
                || (f.getFurnishingTypes() != null && !f.getFurnishingTypes().isEmpty())
                || f.getMinimumRent() != null
                || f.getMaximumRent() != null
                || f.getMaximumDeposit() != null
                || Boolean.TRUE.equals(f.getBrokerageFree())
                || Boolean.TRUE.equals(f.getNegotiable())
                || Boolean.TRUE.equals(f.getAvailableNow())
                || f.getAvailableBy() != null
                || (f.getAmenities() != null && !f.getAmenities().isEmpty())
                || (f.getFoodPreference() != null && !f.getFoodPreference().isBlank())
                || (f.getSmokingPolicy() != null && !f.getSmokingPolicy().isBlank())
                || (f.getDrinkingPolicy() != null && !f.getDrinkingPolicy().isBlank())
                || (f.getPetPolicy() != null && !f.getPetPolicy().isBlank())
                || (f.getGuestPolicy() != null && !f.getGuestPolicy().isBlank())
                || (f.getCleanlinessPreference() != null && !f.getCleanlinessPreference().isBlank())
                || (f.getSleepSchedule() != null && !f.getSleepSchedule().isBlank());
    }

    @Override
    @Transactional(readOnly = true)
    public PropertyDetailsResponseDTO getFlatDetails(UUID viewerId, UUID listingId) {
        FlatListing listing = discoveryRepository.findById(listingId)
                .orElseThrow(() -> new ListingNotFoundException("This property listing is no longer available."));

        // Strictly enforce visibility — direct UUID probing cannot leak drafts/paused/removed/suspended listings
        boolean isEligible = listing.getStatus() == ListingStatus.ACTIVE
                && listing.getPublishedRevisionId() != null
                && listing.getOwner().getAccountStatus() == AccountStatus.ACTIVE;

        if (!isEligible) {
            throw new ListingNotFoundException("This property listing is no longer available.");
        }

        FlatListingRevision published = revisionRepository.findFullById(listing.getPublishedRevisionId())
                .orElseThrow(() -> new ListingNotFoundException("This property listing is no longer available."));

        List<ListingRevisionImage> images = revisionImageRepository.findAllByRevisionIdWithImage(published.getId());
        UserProfile ownerProfile = userProfileRepository.findByUserId(listing.getOwner().getId()).orElse(null);

        boolean saved = viewerId != null && savedListingRepository.existsByUserIdAndListingId(viewerId, listingId);
        boolean owned = viewerId != null && listing.getOwner().getId().equals(viewerId);

        return discoveryMapper.toDetailsDTO(listing, published, images, ownerProfile, saved, owned);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PropertySuggestionResponseDTO> getSuggestions(String query, int limit) {
        int max = Math.min(DiscoveryConstants.MAX_SUGGESTIONS, Math.max(1, limit));
        String raw = query == null ? "" : query.trim().toLowerCase();
        if (raw.isEmpty()) {
            return discoveryRepository.findDistinctActiveCities().stream()
                    .limit(max)
                    .map(city -> PropertySuggestionResponseDTO.builder()
                            .type("CITY")
                            .label(city)
                            .subtitle("City")
                            .city(city)
                            .build())
                    .toList();
        }

        String aliasNormalized = DiscoveryConstants.CITY_ALIASES.get(raw);
        String effective = aliasNormalized != null ? aliasNormalized.toLowerCase() : raw;
        String pattern = "%" + effective + "%";

        List<PropertySuggestionResponseDTO> out = new ArrayList<>();
        Set<String> seenCities = new HashSet<>();

        for (Object[] row : discoveryRepository.findMatchingActiveLocations(pattern)) {
            if (out.size() >= max) break;
            String city = (String) row[0];
            String locality = (String) row[1];
            if (city != null && seenCities.add(city.toLowerCase())
                    && city.toLowerCase().contains(effective)) {
                out.add(PropertySuggestionResponseDTO.builder()
                        .type("CITY")
                        .label(city)
                        .subtitle("City")
                        .city(city)
                        .build());
            }
            if (out.size() >= max) break;
            if (locality != null && (locality.toLowerCase().contains(effective)
                    || (city != null && city.toLowerCase().contains(effective)))) {
                out.add(PropertySuggestionResponseDTO.builder()
                        .type("LOCALITY")
                        .label(locality)
                        .subtitle(city)
                        .city(city)
                        .locality(locality)
                        .build());
            }
        }

        if (out.size() < max) {
            for (Object[] row : discoveryRepository.findMatchingActiveTitles(pattern)) {
                if (out.size() >= max) break;
                UUID id = (UUID) row[0];
                String title = (String) row[1];
                String locality = (String) row[2];
                String city = (String) row[3];
                String sub = List.of(locality == null ? "" : locality, city == null ? "" : city)
                        .stream().filter(s -> !s.isBlank()).reduce((a, b) -> a + ", " + b).orElse("Listing");
                out.add(PropertySuggestionResponseDTO.builder()
                        .type("LISTING")
                        .label(title)
                        .subtitle(sub)
                        .city(city)
                        .locality(locality)
                        .listingId(id)
                        .build());
            }
        }

        return out;
    }

    @Override
    @Transactional(readOnly = true)
    public List<PropertyCardResponseDTO> getRecommendedFlats(UUID viewerId, int limit) {
        int safeLimit = Math.min(12, Math.max(1, limit));
        PropertyFilterRequestDTO filter = PropertyFilterRequestDTO.builder()
                .sort(PropertySortType.RECOMMENDED)
                .page(0)
                .size(safeLimit)
                .build();
        return searchFlats(viewerId, filter).getItems();
    }

    /**
     * Batch-hydrates published revisions, images, and saved status in minimal queries (ZERO N+1).
     */
    public List<PropertyCardResponseDTO> hydrateCards(UUID viewerId, List<FlatListing> listings) {
        if (listings == null || listings.isEmpty()) return List.of();

        List<UUID> revIds = listings.stream()
                .map(FlatListing::getPublishedRevisionId)
                .filter(java.util.Objects::nonNull)
                .distinct()
                .toList();

        List<UUID> listingIds = listings.stream().map(FlatListing::getId).toList();

        Map<UUID, FlatListingRevision> revMap = new HashMap<>();
        if (!revIds.isEmpty()) {
            revisionRepository.findSummariesByIds(revIds).forEach(r -> revMap.put(r.getId(), r));
        }

        Map<UUID, List<ListingRevisionImage>> imgMap = new HashMap<>();
        if (!revIds.isEmpty()) {
            for (ListingRevisionImage ri : revisionImageRepository.findAllByRevisionIdInWithImage(revIds)) {
                imgMap.computeIfAbsent(ri.getRevisionId(), k -> new ArrayList<>()).add(ri);
            }
        }

        Set<UUID> savedIds = (viewerId == null || listingIds.isEmpty())
                ? Set.of()
                : savedListingRepository.findSavedListingIdsIn(viewerId, listingIds);

        List<PropertyCardResponseDTO> cards = new ArrayList<>(listings.size());
        for (FlatListing listing : listings) {
            FlatListingRevision rev = revMap.get(listing.getPublishedRevisionId());
            if (rev == null) continue;
            List<ListingRevisionImage> imgs = imgMap.getOrDefault(rev.getId(), List.of());
            boolean saved = savedIds.contains(listing.getId());
            boolean owned = viewerId != null && listing.getOwner().getId().equals(viewerId);
            cards.add(discoveryMapper.toCardDTO(listing, rev, imgs, saved, owned));
        }
        return cards;
    }
}
