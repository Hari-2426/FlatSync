package com.flatsync.savedflatmate.serviceimpl;

import com.flatsync.exception.BadRequestException;
import com.flatsync.exception.ResourceNotFoundException;
import com.flatsync.flatmate.entity.FlatmateDiscoveryProfile;
import com.flatsync.flatmate.enums.DiscoveryVisibility;
import com.flatsync.flatmate.repository.FlatmateDiscoveryProfileRepository;
import com.flatsync.flatmate.responsedtos.FlatmateCardResponseDTO;
import com.flatsync.flatmate.service.FlatmateDiscoveryService;
import com.flatsync.moderation.repository.UserBlockRepository;
import com.flatsync.savedflatmate.entity.SavedFlatmate;
import com.flatsync.savedflatmate.repository.SavedFlatmateRepository;
import com.flatsync.savedflatmate.responsedtos.SavedFlatmateActionResponseDTO;
import com.flatsync.savedflatmate.service.SavedFlatmateService;
import com.flatsync.user.enums.AccountStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SavedFlatmateServiceImpl implements SavedFlatmateService {

    private final SavedFlatmateRepository savedFlatmateRepository;
    private final FlatmateDiscoveryProfileRepository discoveryProfileRepository;
    private final UserBlockRepository userBlockRepository;
    private final FlatmateDiscoveryService discoveryService;

    @Override
    @Transactional
    public SavedFlatmateActionResponseDTO save(UUID viewerId, UUID profileId) {
        FlatmateDiscoveryProfile target = discoveryProfileRepository.findByIdWithUser(profileId)
                .orElseThrow(() -> new ResourceNotFoundException("PROFILE_NOT_FOUND", "Flatmate profile not found."));
        UUID targetUserId = target.getUser().getId();

        if (targetUserId.equals(viewerId)) {
            throw new BadRequestException("CANNOT_SAVE_SELF", "You cannot save your own profile.");
        }
        if (target.getUser().getAccountStatus() != AccountStatus.ACTIVE
                || target.getVisibility() != DiscoveryVisibility.VISIBLE
                || userBlockRepository.isBlockedEitherDirection(viewerId, targetUserId)) {
            throw new ResourceNotFoundException("PROFILE_NOT_FOUND", "Flatmate profile is not available.");
        }

        savedFlatmateRepository.insertIgnore(UUID.randomUUID(), viewerId, targetUserId);
        long total = savedFlatmateRepository.findAllSavedUserIds(viewerId).size();

        return SavedFlatmateActionResponseDTO.builder()
                .profileId(profileId)
                .saved(true)
                .totalSaved(total)
                .build();
    }

    @Override
    @Transactional
    public SavedFlatmateActionResponseDTO unsave(UUID viewerId, UUID profileId) {
        FlatmateDiscoveryProfile target = discoveryProfileRepository.findByIdWithUser(profileId).orElse(null);
        if (target != null) {
            savedFlatmateRepository.deleteByUserIdAndSavedUserId(viewerId, target.getUser().getId());
        }
        long total = savedFlatmateRepository.findAllSavedUserIds(viewerId).size();
        return SavedFlatmateActionResponseDTO.builder()
                .profileId(profileId)
                .saved(false)
                .totalSaved(total)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<FlatmateCardResponseDTO> listSaved(UUID viewerId, String search, int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(48, Math.max(1, size));
        PageRequest pageable = PageRequest.of(safePage, safeSize);

        Page<SavedFlatmate> savedPage = savedFlatmateRepository.findActiveSavedByUserId(viewerId, pageable);
        List<UUID> targetUserIds = savedPage.getContent().stream()
                .map(sf -> sf.getSavedUser().getId())
                .toList();

        List<FlatmateCardResponseDTO> cards = discoveryService.hydrateCardsByUserIds(viewerId, targetUserIds, false);

        if (search != null && !search.isBlank()) {
            String q = search.trim().toLowerCase();
            cards = cards.stream().filter(c ->
                    (c.getDisplayName() != null && c.getDisplayName().toLowerCase().contains(q))
                            || (c.getCity() != null && c.getCity().toLowerCase().contains(q))
                            || (c.getPrimaryLocality() != null && c.getPrimaryLocality().toLowerCase().contains(q))
            ).toList();
        }

        return new PageImpl<>(cards, pageable, savedPage.getTotalElements());
    }

    @Override
    @Transactional(readOnly = true)
    public List<UUID> listSavedProfileIds(UUID viewerId) {
        List<UUID> targetUserIds = List.copyOf(savedFlatmateRepository.findAllSavedUserIds(viewerId));
        if (targetUserIds.isEmpty()) return List.of();
        return discoveryProfileRepository.findAllByUserIdInWithUser(targetUserIds).stream()
                .map(FlatmateDiscoveryProfile::getId)
                .toList();
    }
}
