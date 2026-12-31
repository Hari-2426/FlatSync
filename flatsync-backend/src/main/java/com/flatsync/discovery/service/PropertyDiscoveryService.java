package com.flatsync.discovery.service;

import com.flatsync.discovery.requestdtos.PropertyFilterRequestDTO;
import com.flatsync.discovery.responsedtos.PropertyCardResponseDTO;
import com.flatsync.discovery.responsedtos.PropertyDetailsResponseDTO;
import com.flatsync.discovery.responsedtos.PropertySearchResponseDTO;
import com.flatsync.discovery.responsedtos.PropertySuggestionResponseDTO;

import java.util.List;
import java.util.UUID;

public interface PropertyDiscoveryService {

    PropertySearchResponseDTO searchFlats(UUID viewerId, PropertyFilterRequestDTO filter);

    PropertyDetailsResponseDTO getFlatDetails(UUID viewerId, UUID listingId);

    List<PropertySuggestionResponseDTO> getSuggestions(String query, int limit);

    List<PropertyCardResponseDTO> getRecommendedFlats(UUID viewerId, int limit);
}
