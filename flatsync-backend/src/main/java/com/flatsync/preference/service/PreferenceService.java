package com.flatsync.preference.service;

import com.flatsync.preference.requestdtos.DiscoveryPreferenceRequestDTO;
import com.flatsync.preference.requestdtos.LifestylePreferenceRequestDTO;
import com.flatsync.preference.responsedtos.DiscoveryPreferenceResponseDTO;
import com.flatsync.preference.responsedtos.LifestylePreferenceResponseDTO;

import java.util.UUID;

public interface PreferenceService {

    LifestylePreferenceResponseDTO getLifestylePreferences(UUID userId);

    LifestylePreferenceResponseDTO updateLifestylePreferences(UUID userId, LifestylePreferenceRequestDTO request);

    DiscoveryPreferenceResponseDTO getDiscoveryPreferences(UUID userId);

    DiscoveryPreferenceResponseDTO updateDiscoveryPreferences(UUID userId, DiscoveryPreferenceRequestDTO request);
}
