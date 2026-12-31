package com.flatsync.location.service;

import com.flatsync.location.entity.City;
import com.flatsync.location.requestdtos.UpdateSearchLocationRequestDTO;
import com.flatsync.location.responsedtos.LocationResponseDTO;
import com.flatsync.location.responsedtos.LocationSuggestionResponseDTO;
import com.flatsync.location.responsedtos.RecentLocationResponseDTO;
import com.flatsync.location.responsedtos.SearchLocationResponseDTO;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LocationService {

    List<LocationSuggestionResponseDTO> searchLocations(String query, boolean includeProperties, int limit);

    List<LocationResponseDTO> getPopularCities();

    Optional<City> resolveExactCity(String rawInput);

    SearchLocationResponseDTO getSelectedLocation(UUID userId);

    SearchLocationResponseDTO updateSelectedLocation(UUID userId, UpdateSearchLocationRequestDTO request);

    List<RecentLocationResponseDTO> getRecentLocations(UUID userId);

    void removeRecentLocation(UUID userId, UUID recentId);

    void clearRecentLocations(UUID userId);
}
