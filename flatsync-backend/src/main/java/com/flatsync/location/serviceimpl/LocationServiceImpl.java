package com.flatsync.location.serviceimpl;

import com.flatsync.discovery.constants.DiscoveryConstants;
import com.flatsync.discovery.repository.PropertyDiscoveryRepository;
import com.flatsync.exception.BadRequestException;
import com.flatsync.exception.ResourceNotFoundException;
import com.flatsync.location.constants.LocationConstants;
import com.flatsync.location.entity.City;
import com.flatsync.location.entity.UserSearchLocation;
import com.flatsync.location.enums.LocationMode;
import com.flatsync.location.enums.LocationType;
import com.flatsync.location.repository.LocationRepository;
import com.flatsync.location.repository.UserSearchLocationRepository;
import com.flatsync.location.requestdtos.UpdateSearchLocationRequestDTO;
import com.flatsync.location.responsedtos.LocationResponseDTO;
import com.flatsync.location.responsedtos.LocationSuggestionResponseDTO;
import com.flatsync.location.responsedtos.RecentLocationResponseDTO;
import com.flatsync.location.responsedtos.SearchLocationResponseDTO;
import com.flatsync.location.service.LocationService;
import com.flatsync.user.entity.User;
import com.flatsync.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class LocationServiceImpl implements LocationService {

    private final LocationRepository locationRepository;
    private final UserSearchLocationRepository userSearchLocationRepository;
    private final PropertyDiscoveryRepository discoveryRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    public List<LocationSuggestionResponseDTO> searchLocations(String query, boolean includeProperties, int limit) {
        int max = Math.min(LocationConstants.MAX_SEARCH_SUGGESTIONS, Math.max(1, limit));
        String cleaned = cleanQuery(query);

        List<LocationSuggestionResponseDTO> results = new ArrayList<>();
        Set<String> seenCities = new HashSet<>();
        Set<String> seenLocalities = new HashSet<>();

        if (cleaned.isEmpty()) {
            return locationRepository.findPopularCities().stream()
                    .limit(max)
                    .map(c -> LocationSuggestionResponseDTO.builder()
                            .type(LocationType.CITY)
                            .label(c.getCanonicalName())
                            .subtitle(c.getStateName())
                            .city(c.getCanonicalName())
                            .state(c.getStateName())
                            .cityId(c.getId())
                            .build())
                    .toList();
        }

        String lower = cleaned.toLowerCase();
        String aliasMapped = DiscoveryConstants.CITY_ALIASES.get(lower);
        String effectiveLower = aliasMapped != null ? aliasMapped.toLowerCase() : lower;
        String pattern = "%" + effectiveLower + "%";
        String prefix = effectiveLower + "%";

        // 1. CITIES — from authoritative Indian cities reference table (works even with 0 listings!)
        for (City city : locationRepository.searchCities(effectiveLower, prefix, pattern)) {
            if (results.size() >= max) break;
            String key = city.getCanonicalName().toLowerCase() + "|" + city.getStateName().toLowerCase();
            if (seenCities.add(key)) {
                results.add(LocationSuggestionResponseDTO.builder()
                        .type(LocationType.CITY)
                        .label(city.getCanonicalName())
                        .subtitle(city.getStateName())
                        .city(city.getCanonicalName())
                        .state(city.getStateName())
                        .cityId(city.getId())
                        .build());
            }
        }

        // 2. LOCALITIES — from active published listings (no private street addresses!)
        if (results.size() < max) {
            for (Object[] row : discoveryRepository.findMatchingActiveLocations("%" + lower + "%")) {
                if (results.size() >= max) break;
                String cityName = (String) row[0];
                String localityName = (String) row[1];
                if (localityName == null || cityName == null) continue;
                String locKey = localityName.toLowerCase() + "|" + cityName.toLowerCase();
                if (localityName.toLowerCase().contains(lower) && seenLocalities.add(locKey)) {
                    String stateName = resolveExactCity(cityName).map(City::getStateName).orElse(null);
                    results.add(LocationSuggestionResponseDTO.builder()
                            .type(LocationType.LOCALITY)
                            .label(localityName)
                            .subtitle(stateName != null ? cityName + ", " + stateName : cityName)
                            .city(cityName)
                            .state(stateName)
                            .locality(localityName)
                            .build());
                }
            }
        }

        // 3. PROPERTIES — optional matching published listing titles (only for Find a Flat search bar)
        if (includeProperties && results.size() < max) {
            for (Object[] row : discoveryRepository.findMatchingActiveTitles("%" + lower + "%")) {
                if (results.size() >= max) break;
                UUID listingId = (UUID) row[0];
                String title = (String) row[1];
                String locality = (String) row[2];
                String city = (String) row[3];
                if (title == null) continue;
                String sub = List.of(locality == null ? "" : locality, city == null ? "" : city)
                        .stream().filter(s -> !s.isBlank()).reduce((a, b) -> a + ", " + b).orElse("Listing");
                results.add(LocationSuggestionResponseDTO.builder()
                        .type(LocationType.PROPERTY)
                        .label(title)
                        .subtitle(sub)
                        .city(city)
                        .locality(locality)
                        .listingId(listingId)
                        .build());
            }
        }

        return results;
    }

    @Override
    @Transactional(readOnly = true)
    public List<LocationResponseDTO> getPopularCities() {
        return locationRepository.findPopularCities().stream()
                .map(c -> LocationResponseDTO.builder()
                        .id(c.getId())
                        .city(c.getCanonicalName())
                        .state(c.getStateName())
                        .unionTerritory(c.isUnionTerritory())
                        .popular(c.isPopular())
                        .build())
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<City> resolveExactCity(String rawInput) {
        String cleaned = cleanQuery(rawInput);
        if (cleaned.isEmpty()) return Optional.empty();
        String lower = cleaned.toLowerCase();
        String aliasMapped = DiscoveryConstants.CITY_ALIASES.get(lower);
        String target = aliasMapped != null ? aliasMapped.toLowerCase() : lower;
        List<City> candidates = locationRepository.findExactCandidates(target, "%" + lower + "%");
        return candidates.stream()
                .filter(c -> c.matchesAliasOrName(lower) || c.matchesAliasOrName(target))
                .findFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public SearchLocationResponseDTO getSelectedLocation(UUID userId) {
        return userSearchLocationRepository.findByUserIdAndCurrentSelectionTrue(userId)
                .map(this::toSearchLocationDTO)
                .orElse(null);
    }

    @Override
    @Transactional
    public SearchLocationResponseDTO updateSelectedLocation(UUID userId, UpdateSearchLocationRequestDTO request) {
        // Acquire per-user row lock so concurrent rapid city switches never hit uq_user_current_search_loc
        User user = userRepository.findByIdForUpdate(userId)
                .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "User account not found."));

        LocationMode mode = request.getLocationMode();
        String source = (request.getLocationSource() == null || request.getLocationSource().isBlank())
                ? "MANUAL" : request.getLocationSource().trim().toUpperCase();

        userSearchLocationRepository.clearCurrentSelection(userId);
        userSearchLocationRepository.flush();

        if (mode == LocationMode.ALL_CITIES) {
            UserSearchLocation saved = userSearchLocationRepository.saveAndFlush(
                    UserSearchLocation.builder()
                            .user(user)
                            .locationMode(LocationMode.ALL_CITIES)
                            .locationSource(source)
                            .currentSelection(true)
                            .selectedAt(Instant.now())
                            .build()
            );
            return toSearchLocationDTO(saved);
        }

        String rawCity = cleanQuery(request.getCity());
        if (rawCity.isEmpty()) {
            throw new BadRequestException("CITY_REQUIRED", "City name is required when location mode is CITY.");
        }

        Optional<City> matched = resolveExactCity(rawCity);
        String canonicalCity = matched.map(City::getCanonicalName)
                .orElse(DiscoveryConstants.normalizeCity(rawCity));
        String stateName = matched.map(City::getStateName)
                .orElse(trimToNull(request.getState()));
        String locality = trimToNull(request.getLocality());

        // Prevent duplicate recent rows for same city/locality
        if (locality == null) {
            userSearchLocationRepository.deleteDuplicateRecentNoLocality(userId, canonicalCity);
        } else {
            userSearchLocationRepository.deleteDuplicateRecentWithLocality(userId, canonicalCity, locality);
        }

        UserSearchLocation saved = userSearchLocationRepository.saveAndFlush(
                UserSearchLocation.builder()
                        .user(user)
                        .cityName(canonicalCity)
                        .stateName(stateName)
                        .localityName(locality)
                        .locationMode(LocationMode.CITY)
                        .locationSource(source)
                        .currentSelection(true)
                        .selectedAt(Instant.now())
                        .build()
        );

        // Cap recent history strictly at MAX_RECENT_LOCATIONS (5)
        List<UserSearchLocation> allRecent = userSearchLocationRepository.findRecentByUserId(userId);
        if (allRecent.size() > LocationConstants.MAX_RECENT_LOCATIONS) {
            List<UserSearchLocation> toRemove = allRecent.subList(LocationConstants.MAX_RECENT_LOCATIONS, allRecent.size());
            userSearchLocationRepository.deleteAll(toRemove);
        }

        return toSearchLocationDTO(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<RecentLocationResponseDTO> getRecentLocations(UUID userId) {
        return userSearchLocationRepository.findRecentByUserId(userId).stream()
                .limit(LocationConstants.MAX_RECENT_LOCATIONS)
                .map(u -> RecentLocationResponseDTO.builder()
                        .id(u.getId())
                        .city(u.getCityName())
                        .state(u.getStateName())
                        .locality(u.getLocalityName())
                        .selectedAt(u.getSelectedAt())
                        .build())
                .toList();
    }

    @Override
    @Transactional
    public void removeRecentLocation(UUID userId, UUID recentId) {
        userSearchLocationRepository.deleteRecentByIdAndUserId(recentId, userId);
    }

    @Override
    @Transactional
    public void clearRecentLocations(UUID userId) {
        userSearchLocationRepository.clearNonCurrentRecentByUserId(userId);
    }

    private SearchLocationResponseDTO toSearchLocationDTO(UserSearchLocation loc) {
        return SearchLocationResponseDTO.builder()
                .locationMode(loc.getLocationMode())
                .city(loc.getCityName())
                .state(loc.getStateName())
                .locality(loc.getLocalityName())
                .locationSource(loc.getLocationSource())
                .selectedAt(loc.getSelectedAt())
                .build();
    }

    private String cleanQuery(String raw) {
        if (raw == null) return "";
        return raw.trim().replaceAll("\\s+", " ");
    }

    private String trimToNull(String val) {
        if (val == null) return null;
        String t = val.trim();
        return t.isEmpty() ? null : t;
    }
}
