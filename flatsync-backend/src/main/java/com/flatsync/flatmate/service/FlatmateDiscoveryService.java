package com.flatsync.flatmate.service;

import com.flatsync.flatmate.requestdtos.FlatmateFilterRequestDTO;
import com.flatsync.flatmate.responsedtos.CompatibilityResponseDTO;
import com.flatsync.flatmate.responsedtos.FlatmateCardResponseDTO;
import com.flatsync.flatmate.responsedtos.FlatmateDetailsResponseDTO;
import com.flatsync.flatmate.responsedtos.FlatmateSearchResponseDTO;
import com.flatsync.integration.fileupload.service.FileStorageService;

import java.util.List;
import java.util.UUID;

public interface FlatmateDiscoveryService {

    FlatmateSearchResponseDTO searchFlatmates(UUID viewerId, FlatmateFilterRequestDTO filter);

    FlatmateDetailsResponseDTO getFlatmateDetails(UUID viewerId, UUID profileId);

    CompatibilityResponseDTO getCompatibility(UUID viewerId, UUID profileId);

    FileStorageService.LoadedFile loadVisibleAvatar(UUID viewerId, UUID profileId);

    List<FlatmateCardResponseDTO> hydrateCardsByUserIds(UUID viewerId, List<UUID> targetUserIds, boolean includeHidden);
}
