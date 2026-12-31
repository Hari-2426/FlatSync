package com.flatsync.flatmate.service;

import com.flatsync.flatmate.requestdtos.UpdateFlatmateProfileRequestDTO;
import com.flatsync.flatmate.requestdtos.UpdateVisibilityRequestDTO;
import com.flatsync.flatmate.responsedtos.FlatmateProfilePreviewResponseDTO;
import com.flatsync.flatmate.responsedtos.FlatmateProfileResponseDTO;

import java.util.UUID;

public interface FlatmateProfileService {

    FlatmateProfileResponseDTO getMyProfile(UUID userId);

    FlatmateProfilePreviewResponseDTO getMyPreview(UUID userId);

    FlatmateProfileResponseDTO updateMyProfile(UUID userId, UpdateFlatmateProfileRequestDTO request);

    FlatmateProfileResponseDTO updateVisibility(UUID userId, UpdateVisibilityRequestDTO request);
}
