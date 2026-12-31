package com.flatsync.savedflatmate.service;

import com.flatsync.flatmate.responsedtos.FlatmateCardResponseDTO;
import com.flatsync.savedflatmate.responsedtos.SavedFlatmateActionResponseDTO;
import org.springframework.data.domain.Page;

import java.util.List;
import java.util.UUID;

public interface SavedFlatmateService {

    SavedFlatmateActionResponseDTO save(UUID viewerId, UUID profileId);

    SavedFlatmateActionResponseDTO unsave(UUID viewerId, UUID profileId);

    Page<FlatmateCardResponseDTO> listSaved(UUID viewerId, String search, int page, int size);

    List<UUID> listSavedProfileIds(UUID viewerId);
}
