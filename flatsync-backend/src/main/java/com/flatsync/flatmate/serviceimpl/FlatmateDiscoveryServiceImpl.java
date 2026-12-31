package com.flatsync.flatmate.serviceimpl;

import com.flatsync.connection.entity.ConnectionRequest;
import com.flatsync.connection.enums.ConnectionStatus;
import com.flatsync.connection.repository.ConnectionRequestRepository;
import com.flatsync.exception.ResourceNotFoundException;
import com.flatsync.flatmate.entity.FlatmateDiscoveryProfile;
import com.flatsync.flatmate.enums.DiscoveryVisibility;
import com.flatsync.flatmate.enums.FlatmateIntent;
import com.flatsync.flatmate.enums.FlatmateSortType;
import com.flatsync.flatmate.mapper.FlatmateMapper;
import com.flatsync.flatmate.repository.FlatmateDiscoveryProfileRepository;
import com.flatsync.flatmate.requestdtos.FlatmateFilterRequestDTO;
import com.flatsync.flatmate.responsedtos.CompatibilityResponseDTO;
import com.flatsync.flatmate.responsedtos.FlatmateCardResponseDTO;
import com.flatsync.flatmate.responsedtos.FlatmateDetailsResponseDTO;
import com.flatsync.flatmate.responsedtos.FlatmateSearchResponseDTO;
import com.flatsync.flatmate.service.CompatibilityService;
import com.flatsync.flatmate.service.FlatmateDiscoveryService;
import com.flatsync.flatmate.validator.FlatmateValidator;
import com.flatsync.integration.fileupload.service.FileStorageService;
import com.flatsync.listing.entity.FlatListing;
import com.flatsync.listing.entity.FlatListingRevision;
import com.flatsync.listing.entity.ListingRevisionImage;
import com.flatsync.listing.enums.ListingStatus;
import com.flatsync.listing.mapper.ListingMapper;
import com.flatsync.listing.repository.ListingRepository;
import com.flatsync.listing.repository.ListingRevisionImageRepository;
import com.flatsync.listing.repository.ListingRevisionRepository;
import com.flatsync.location.entity.City;
import com.flatsync.location.service.LocationService;
import com.flatsync.moderation.repository.UserBlockRepository;
import com.flatsync.preference.entity.DiscoveryPreference;
import com.flatsync.preference.entity.LifestylePreference;
import com.flatsync.preference.repository.DiscoveryPreferenceRepository;
import com.flatsync.preference.repository.LifestylePreferenceRepository;
import com.flatsync.profile.entity.UserProfile;
import com.flatsync.profile.repository.UserProfileRepository;
import com.flatsync.savedflatmate.repository.SavedFlatmateRepository;
import com.flatsync.user.enums.AccountStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FlatmateDiscoveryServiceImpl implements FlatmateDiscoveryService {

    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Kolkata");

    private final FlatmateDiscoveryProfileRepository discoveryProfileRepository;
    private final UserProfileRepository userProfileRepository;
    private final DiscoveryPreferenceRepository discoveryPreferenceRepository;
    private final LifestylePreferenceRepository lifestylePreferenceRepository;
    private final ListingRepository listingRepository;
    private final ListingRevisionRepository revisionRepository;
    private final ListingRevisionImageRepository revisionImageRepository;
    private final SavedFlatmateRepository savedFlatmateRepository;
    private final ConnectionRequestRepository connectionRequestRepository;
    private final UserBlockRepository userBlockRepository;
    private final LocationService locationService;
    private final CompatibilityService compatibilityService;
    private final FlatmateMapper mapper;
    private final FlatmateValidator validator;
    private final ListingMapper listingMapper;
    private final FileStorageService fileStorageService;

    @Override
    @Transactional(readOnly = true)
    public FlatmateSearchResponseDTO searchFlatmates(UUID viewerId, FlatmateFilterRequestDTO filter) {
        FlatmateFilterRequestDTO safe = filter != null ? filter : new FlatmateFilterRequestDTO();
        validator.validateFilter(safe);

        // Canonicalize city & prevent conflicting city+keyword searches (same fix as Find a Flat!)
        if (safe.getCity() != null && !safe.getCity().isBlank()) {
            Optional<City> exact = locationService.resolveExactCity(safe.getCity());
            exact.ifPresent(c -> safe.setCity(c.getCanonicalName()));
        }
        if (safe.getSearch() != null && !safe.getSearch().isBlank()) {
            Optional<City> kwCity = locationService.resolveExactCity(safe.getSearch());
            if (kwCity.isPresent()) {
                String canonical = kwCity.get().getCanonicalName();
                if (safe.getCity() == null || safe.getCity().isBlank()) {
                    safe.setCity(canonical);
                    safe.setSearch(null);
                } else if (safe.getCity().equalsIgnoreCase(canonical)) {
                    safe.setSearch(null);
                }
            }
        }

        // Load eligible VISIBLE non-self profiles and exclude blocked users in either direction
        Set<UUID> blockedIds = userBlockRepository.findAllBlockedPeerIds(viewerId);
        List<FlatmateDiscoveryProfile> allCandidates = discoveryProfileRepository
                .findAllEligibleVisibleExcluding(DiscoveryVisibility.VISIBLE, viewerId)
                .stream()
                .filter(p -> !blockedIds.contains(p.getUser().getId()))
                .toList();

        if (allCandidates.isEmpty()) {
            return FlatmateSearchResponseDTO.builder()
                    .items(List.of())
                    .page(safe.getPage())
                    .size(safe.getSize())
                    .totalElements(0)
                    .totalPages(0)
                    .hasNext(false)
                    .appliedCity(safe.getCity())
                    .emptyReason("NO_PROFILES_ANYWHERE")
                    .availableCities(List.of())
                    .build();
        }

        // Batch-hydrate viewer + all candidate dependencies (zero N+1!)
        List<UUID> allUserIds = new ArrayList<>(allCandidates.size() + 1);
        allUserIds.add(viewerId);
        allCandidates.forEach(c -> allUserIds.add(c.getUser().getId()));

        FlatmateDiscoveryProfile viewerFdp = discoveryProfileRepository.findByUserIdWithUser(viewerId).orElse(null);
        BatchContext ctx = loadBatchContext(allUserIds, allCandidates);
        FlatmateMapper.ResolvedProfile viewerResolved = resolveSingle(viewerId, viewerFdp, ctx);

        List<UUID> candidateUserIds = allCandidates.stream().map(c -> c.getUser().getId()).toList();
        Set<UUID> savedSet = savedFlatmateRepository.findSavedUserIdsIn(viewerId, candidateUserIds);
        Map<UUID, ConnectionRequest> relMap = buildRelationshipMap(viewerId, candidateUserIds);

        Set<String> availableCities = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        int cityMatchCount = 0;

        List<ScoredCard> matched = new ArrayList<>();
        for (FlatmateDiscoveryProfile fdp : allCandidates) {
            UUID cid = fdp.getUser().getId();
            UserProfile up = ctx.userProfiles.get(cid);
            FlatmateMapper.ResolvedProfile resolved = resolveSingle(cid, fdp, ctx);
            if (resolved.city() != null && !resolved.city().isBlank()) {
                availableCities.add(resolved.city());
            }

            if (safe.getCity() != null && !safe.getCity().isBlank()) {
                if (resolved.city() == null || !resolved.city().equalsIgnoreCase(safe.getCity())) {
                    continue;
                }
                cityMatchCount++;
            }

            if (!matchesFilters(fdp, up, resolved, safe)) {
                continue;
            }

            CompatibilityResponseDTO compat = compatibilityService.calculate(viewerResolved.snapshot(), resolved.snapshot());
            ConnectionRequest rel = relMap.get(cid);
            ConnectionStatus relStatus = rel != null ? rel.getStatus() : ConnectionStatus.NONE;
            boolean incoming = rel != null && rel.getReceiver().getId().equals(viewerId) && relStatus == ConnectionStatus.PENDING;

            String avatarUrl = (up != null && up.getProfileImageKey() != null && !up.getProfileImageKey().isBlank())
                    ? "/api/v1/flatmates/" + fdp.getId() + "/avatar"
                    : null;

            FlatmateCardResponseDTO card = FlatmateCardResponseDTO.builder()
                    .profileId(fdp.getId())
                    .displayName(fdp.getUser().getFullName())
                    .avatarUrl(avatarUrl)
                    .emailVerified(fdp.getUser().isEmailVerified())
                    .occupation(up != null ? up.getOccupation() : null)
                    .intent(resolved.intent())
                    .city(resolved.city())
                    .primaryLocality(resolved.localities().isEmpty() ? null : resolved.localities().get(0))
                    .localities(resolved.localities())
                    .minBudget(resolved.minBudget())
                    .maxBudget(resolved.maxBudget())
                    .monthlyRent(resolved.monthlyRent())
                    .pricingBasis(resolved.pricingBasis())
                    .moveInDate(resolved.moveInDate())
                    .availableNow(resolved.availableNow())
                    .flexibleMoveIn(resolved.flexibleMoveIn())
                    .roomPreference(resolved.roomPref())
                    .lifestyleTags(resolved.cardTags())
                    .compatibilityScore(compat.getScore())
                    .comparedFactors(compat.getComparedFactors())
                    .saved(savedSet.contains(cid))
                    .connectionStatus(relStatus)
                    .connectionRequestId(rel != null ? rel.getId() : null)
                    .incomingRequest(incoming)
                    .build();

            int intentPriority = computeIntentPriority(viewerResolved.intent(), resolved.intent(), safe.getIntent());
            matched.add(new ScoredCard(card, resolved, fdp, intentPriority));
        }

        // GLOBAL sorting BEFORE pagination
        FlatmateSortType sort = safe.getSort() != null ? safe.getSort() : FlatmateSortType.BEST_MATCH;
        matched.sort(buildComparator(sort));

        int total = matched.size();
        int size = safe.getSize();
        int page = safe.getPage();
        int fromIdx = Math.min(page * size, total);
        int toIdx = Math.min(fromIdx + size, total);
        List<FlatmateCardResponseDTO> pageItems = matched.subList(fromIdx, toIdx).stream()
                .map(ScoredCard::card)
                .toList();

        int totalPages = total == 0 ? 0 : (int) Math.ceil((double) total / size);
        String emptyReason = "NONE";
        if (total == 0) {
            if (safe.getCity() != null && !safe.getCity().isBlank() && cityMatchCount == 0) {
                emptyReason = "NO_PROFILES_IN_CITY";
            } else {
                emptyReason = "FILTERS_TOO_RESTRICTIVE";
            }
        }

        return FlatmateSearchResponseDTO.builder()
                .items(pageItems)
                .page(page)
                .size(size)
                .totalElements(total)
                .totalPages(totalPages)
                .hasNext(page + 1 < totalPages)
                .appliedCity(safe.getCity())
                .emptyReason(emptyReason)
                .availableCities(new ArrayList<>(availableCities))
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public FlatmateDetailsResponseDTO getFlatmateDetails(UUID viewerId, UUID profileId) {
        FlatmateDiscoveryProfile fdp = loadAuthorizedVisibleProfile(viewerId, profileId, true);
        UUID targetId = fdp.getUser().getId();

        FlatmateDiscoveryProfile viewerFdp = discoveryProfileRepository.findByUserIdWithUser(viewerId).orElse(null);
        BatchContext ctx = loadBatchContext(List.of(viewerId, targetId), List.of(fdp));

        FlatmateMapper.ResolvedProfile viewerRes = resolveSingle(viewerId, viewerFdp, ctx);
        FlatmateMapper.ResolvedProfile targetRes = resolveSingle(targetId, fdp, ctx);
        CompatibilityResponseDTO compat = compatibilityService.calculate(viewerRes.snapshot(), targetRes.snapshot());

        UserProfile up = ctx.userProfiles.get(targetId);
        boolean saved = savedFlatmateRepository.existsByUserIdAndSavedUserId(viewerId, targetId);
        UUID[] pair = ConnectionRequest.canonicalPair(viewerId, targetId);
        ConnectionRequest rel = connectionRequestRepository.findActiveForPair(pair[0], pair[1]).orElse(null);
        ConnectionStatus relStatus = rel != null ? rel.getStatus() : ConnectionStatus.NONE;
        boolean incoming = rel != null && rel.getReceiver().getId().equals(viewerId) && relStatus == ConnectionStatus.PENDING;

        String avatarUrl = (up != null && up.getProfileImageKey() != null && !up.getProfileImageKey().isBlank())
                ? "/api/v1/flatmates/" + fdp.getId() + "/avatar"
                : null;

        return FlatmateDetailsResponseDTO.builder()
                .profileId(fdp.getId())
                .displayName(fdp.getUser().getFullName())
                .avatarUrl(avatarUrl)
                .emailVerified(fdp.getUser().isEmailVerified())
                .occupation(up != null ? up.getOccupation() : null)
                .bio(targetRes.bio())
                .intent(targetRes.intent())
                .city(targetRes.city())
                .primaryLocality(targetRes.localities().isEmpty() ? null : targetRes.localities().get(0))
                .localities(targetRes.localities())
                .minBudget(targetRes.minBudget())
                .maxBudget(targetRes.maxBudget())
                .monthlyRent(targetRes.monthlyRent())
                .pricingBasis(targetRes.pricingBasis())
                .moveInDate(targetRes.moveInDate())
                .availableNow(targetRes.availableNow())
                .flexibleMoveIn(targetRes.flexibleMoveIn())
                .roomPreference(targetRes.roomPref())
                .lifestylePreferences(targetRes.lifestyleMap())
                .linkedListing(targetRes.linkedListing())
                .compatibility(compat)
                .saved(saved)
                .connectionStatus(relStatus)
                .connectionRequestId(rel != null ? rel.getId() : null)
                .incomingRequest(incoming)
                .memberSince(fdp.getUser().getCreatedAt())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public CompatibilityResponseDTO getCompatibility(UUID viewerId, UUID profileId) {
        return getFlatmateDetails(viewerId, profileId).getCompatibility();
    }

    @Override
    @Transactional(readOnly = true)
    public FileStorageService.LoadedFile loadVisibleAvatar(UUID viewerId, UUID profileId) {
        FlatmateDiscoveryProfile fdp = discoveryProfileRepository.findByIdWithUser(profileId)
                .orElseThrow(() -> new ResourceNotFoundException("PROFILE_NOT_FOUND", "Profile not found."));
        UUID targetId = fdp.getUser().getId();
        boolean isSelf = viewerId.equals(targetId);

        if (!isSelf) {
            if (userBlockRepository.isBlockedEitherDirection(viewerId, targetId)) {
                throw new ResourceNotFoundException("PROFILE_NOT_FOUND", "Profile not found.");
            }
            if (fdp.getUser().getAccountStatus() != AccountStatus.ACTIVE) {
                throw new ResourceNotFoundException("PROFILE_NOT_FOUND", "Profile not found.");
            }
            if (fdp.getVisibility() != DiscoveryVisibility.VISIBLE) {
                UUID[] pair = ConnectionRequest.canonicalPair(viewerId, targetId);
                boolean hasRel = connectionRequestRepository.findActiveForPair(pair[0], pair[1]).isPresent();
                if (!hasRel) {
                    throw new ResourceNotFoundException("PROFILE_NOT_FOUND", "Profile not found.");
                }
            }
        }

        UserProfile up = userProfileRepository.findByUserId(targetId)
                .orElseThrow(() -> new ResourceNotFoundException("AVATAR_NOT_FOUND", "Avatar not found."));
        if (up.getProfileImageKey() == null || up.getProfileImageKey().isBlank()) {
            throw new ResourceNotFoundException("AVATAR_NOT_FOUND", "Avatar not found.");
        }
        return fileStorageService.loadAvatar(up.getProfileImageKey());
    }

    @Override
    @Transactional(readOnly = true)
    public List<FlatmateCardResponseDTO> hydrateCardsByUserIds(UUID viewerId, List<UUID> targetUserIds, boolean includeHidden) {
        if (targetUserIds == null || targetUserIds.isEmpty()) return List.of();
        List<FlatmateDiscoveryProfile> fdps = discoveryProfileRepository.findAllByUserIdInWithUser(targetUserIds);
        Map<UUID, FlatmateDiscoveryProfile> fdpMap = new HashMap<>();
        fdps.forEach(f -> fdpMap.put(f.getUser().getId(), f));

        List<UUID> allIds = new ArrayList<>(targetUserIds.size() + 1);
        allIds.add(viewerId);
        allIds.addAll(targetUserIds);

        FlatmateDiscoveryProfile viewerFdp = discoveryProfileRepository.findByUserIdWithUser(viewerId).orElse(null);
        BatchContext ctx = loadBatchContext(allIds, fdps);
        FlatmateMapper.ResolvedProfile viewerRes = resolveSingle(viewerId, viewerFdp, ctx);
        Set<UUID> savedSet = savedFlatmateRepository.findSavedUserIdsIn(viewerId, targetUserIds);
        Map<UUID, ConnectionRequest> relMap = buildRelationshipMap(viewerId, targetUserIds);

        List<FlatmateCardResponseDTO> out = new ArrayList<>();
        for (UUID uid : targetUserIds) {
            FlatmateDiscoveryProfile fdp = fdpMap.get(uid);
            if (fdp == null) continue;
            if (!includeHidden && fdp.getVisibility() != DiscoveryVisibility.VISIBLE) continue;

            UserProfile up = ctx.userProfiles.get(uid);
            FlatmateMapper.ResolvedProfile res = resolveSingle(uid, fdp, ctx);
            CompatibilityResponseDTO compat = compatibilityService.calculate(viewerRes.snapshot(), res.snapshot());
            ConnectionRequest rel = relMap.get(uid);
            ConnectionStatus relStatus = rel != null ? rel.getStatus() : ConnectionStatus.NONE;
            boolean incoming = rel != null && rel.getReceiver().getId().equals(viewerId) && relStatus == ConnectionStatus.PENDING;

            String avatarUrl = (up != null && up.getProfileImageKey() != null && !up.getProfileImageKey().isBlank())
                    ? "/api/v1/flatmates/" + fdp.getId() + "/avatar"
                    : null;

            out.add(FlatmateCardResponseDTO.builder()
                    .profileId(fdp.getId())
                    .displayName(fdp.getUser().getFullName())
                    .avatarUrl(avatarUrl)
                    .emailVerified(fdp.getUser().isEmailVerified())
                    .occupation(up != null ? up.getOccupation() : null)
                    .intent(res.intent())
                    .city(res.city())
                    .primaryLocality(res.localities().isEmpty() ? null : res.localities().get(0))
                    .localities(res.localities())
                    .minBudget(res.minBudget())
                    .maxBudget(res.maxBudget())
                    .monthlyRent(res.monthlyRent())
                    .pricingBasis(res.pricingBasis())
                    .moveInDate(res.moveInDate())
                    .availableNow(res.availableNow())
                    .flexibleMoveIn(res.flexibleMoveIn())
                    .roomPreference(res.roomPref())
                    .lifestyleTags(res.cardTags())
                    .compatibilityScore(compat.getScore())
                    .comparedFactors(compat.getComparedFactors())
                    .saved(savedSet.contains(uid))
                    .connectionStatus(relStatus)
                    .connectionRequestId(rel != null ? rel.getId() : null)
                    .incomingRequest(incoming)
                    .build());
        }
        return out;
    }

    private FlatmateDiscoveryProfile loadAuthorizedVisibleProfile(UUID viewerId, UUID profileId, boolean allowConnectedHidden) {
        FlatmateDiscoveryProfile fdp = discoveryProfileRepository.findByIdWithUser(profileId)
                .orElseThrow(() -> new ResourceNotFoundException("PROFILE_NOT_FOUND", "Flatmate profile not found."));
        UUID targetId = fdp.getUser().getId();
        if (targetId.equals(viewerId)
                || fdp.getUser().getAccountStatus() != AccountStatus.ACTIVE
                || !fdp.getUser().isEmailVerified()
                || userBlockRepository.isBlockedEitherDirection(viewerId, targetId)) {
            throw new ResourceNotFoundException("PROFILE_NOT_FOUND", "Flatmate profile not found.");
        }
        if (fdp.getVisibility() != DiscoveryVisibility.VISIBLE) {
            if (allowConnectedHidden) {
                UUID[] pair = ConnectionRequest.canonicalPair(viewerId, targetId);
                boolean hasActiveRel = connectionRequestRepository.findActiveForPair(pair[0], pair[1]).isPresent();
                if (!hasActiveRel) {
                    throw new ResourceNotFoundException("PROFILE_NOT_FOUND", "Flatmate profile is currently hidden.");
                }
            } else {
                throw new ResourceNotFoundException("PROFILE_NOT_FOUND", "Flatmate profile is currently hidden.");
            }
        }
        return fdp;
    }

    private boolean matchesFilters(
            FlatmateDiscoveryProfile fdp,
            UserProfile up,
            FlatmateMapper.ResolvedProfile r,
            FlatmateFilterRequestDTO f
    ) {
        if (f.getIntent() != null && r.intent() != f.getIntent()) {
            return false;
        }
        if (f.getSearch() != null && !f.getSearch().isBlank()) {
            String q = f.getSearch().toLowerCase();
            boolean nameMatch = fdp.getUser().getFullName() != null && fdp.getUser().getFullName().toLowerCase().contains(q);
            boolean cityMatch = r.city() != null && r.city().toLowerCase().contains(q);
            boolean locMatch = r.localities().stream().anyMatch(l -> l.toLowerCase().contains(q));
            boolean occMatch = up != null && up.getOccupation() != null
                    && up.getOccupation().name().toLowerCase().replace('_', ' ').contains(q);
            if (!nameMatch && !cityMatch && !locMatch && !occMatch) return false;
        }
        if (f.getLocalities() != null && !f.getLocalities().isEmpty()) {
            boolean locHit = f.getLocalities().stream()
                    .anyMatch(fl -> r.localities().stream().anyMatch(rl -> rl.equalsIgnoreCase(fl)));
            if (!locHit) return false;
        }
        if (f.getMinimumBudget() != null || f.getMaximumBudget() != null) {
            BigDecimal qMin = f.getMinimumBudget() != null ? f.getMinimumBudget() : BigDecimal.ZERO;
            BigDecimal qMax = f.getMaximumBudget() != null ? f.getMaximumBudget() : BigDecimal.valueOf(10_000_000);
            if (r.intent() == FlatmateIntent.HAS_FLAT) {
                if (r.monthlyRent() == null) return false;
                if (r.monthlyRent().compareTo(qMin) < 0 || r.monthlyRent().compareTo(qMax) > 0) return false;
            } else {
                if (r.minBudget() == null && r.maxBudget() == null) return false;
                BigDecimal cMin = r.minBudget() != null ? r.minBudget() : BigDecimal.ZERO;
                BigDecimal cMax = r.maxBudget() != null ? r.maxBudget() : BigDecimal.valueOf(10_000_000);
                if (cMin.compareTo(qMax) > 0 || cMax.compareTo(qMin) < 0) return false;
            }
        }
        if (f.getRoomPreference() != null && r.roomPref() != f.getRoomPreference()) {
            return false;
        }
        if (Boolean.TRUE.equals(f.getAvailableNow()) && !r.availableNow() && !r.flexibleMoveIn()) {
            return false;
        }
        if (f.getMoveInWithinDays() != null && f.getMoveInWithinDays() > 0 && !r.flexibleMoveIn()) {
            LocalDate cutoff = LocalDate.now(BUSINESS_ZONE).plusDays(f.getMoveInWithinDays());
            if (!r.availableNow() && (r.moveInDate() == null || r.moveInDate().isAfter(cutoff))) return false;
        }
        if (f.getMoveInBy() != null && !r.flexibleMoveIn()) {
            if (!r.availableNow() && (r.moveInDate() == null || r.moveInDate().isAfter(f.getMoveInBy()))) return false;
        }
        if (f.getOccupation() != null && (up == null || up.getOccupation() != f.getOccupation())) {
            return false;
        }

        // Lifestyle filters STRICTLY match ONLY explicitly shared fields!
        Map<String, String> ls = r.lifestyleMap();
        if (f.getFoodPreference() != null && !f.getFoodPreference().name().equals(ls.get("foodPreference"))) return false;
        if (f.getSmoking() != null && !f.getSmoking().name().equals(ls.get("smoking"))) return false;
        if (f.getDrinking() != null && !f.getDrinking().name().equals(ls.get("drinking"))) return false;
        if (f.getCleanliness() != null && !f.getCleanliness().name().equals(ls.get("cleanliness"))) return false;
        if (f.getSleepSchedule() != null && !f.getSleepSchedule().name().equals(ls.get("sleepSchedule"))) return false;
        if (f.getPetPreference() != null && !f.getPetPreference().name().equals(ls.get("petPreference"))) return false;
        if (f.getWorkingMode() != null && !f.getWorkingMode().name().equals(ls.get("workingMode"))) return false;

        return true;
    }

    private int computeIntentPriority(FlatmateIntent viewerIntent, FlatmateIntent candidateIntent, FlatmateIntent explicitFilter) {
        if (explicitFilter != null) return 0;
        if (viewerIntent == FlatmateIntent.HAS_FLAT) {
            return candidateIntent == FlatmateIntent.NEEDS_ROOM ? 0 : (candidateIntent == FlatmateIntent.SEARCH_TOGETHER ? 1 : 2);
        }
        if (viewerIntent == FlatmateIntent.NEEDS_ROOM) {
            return candidateIntent == FlatmateIntent.HAS_FLAT ? 0 : (candidateIntent == FlatmateIntent.SEARCH_TOGETHER ? 1 : 2);
        }
        if (viewerIntent == FlatmateIntent.SEARCH_TOGETHER) {
            return candidateIntent == FlatmateIntent.SEARCH_TOGETHER ? 0 : (candidateIntent == FlatmateIntent.HAS_FLAT ? 1 : 2);
        }
        return 0;
    }

    private Comparator<ScoredCard> buildComparator(FlatmateSortType sort) {
        return switch (sort) {
            case BUDGET_ASC -> Comparator
                    .comparing((ScoredCard s) -> effectiveBudgetSortVal(s.resolved()), Comparator.nullsLast(Comparator.naturalOrder()))
                    .thenComparing(s -> s.fdp().getId());
            case BUDGET_DESC -> Comparator
                    .comparing((ScoredCard s) -> effectiveBudgetSortVal(s.resolved()), Comparator.nullsLast(Comparator.reverseOrder()))
                    .thenComparing(s -> s.fdp().getId());
            case EARLIEST_MOVE_IN -> Comparator
                    .comparingInt((ScoredCard s) -> s.resolved().availableNow() ? 0 : (s.resolved().moveInDate() != null ? 1 : 2))
                    .thenComparing(s -> s.resolved().moveInDate(), Comparator.nullsLast(Comparator.naturalOrder()))
                    .thenComparing(s -> s.fdp().getId());
            case NEWEST -> Comparator
                    .comparing((ScoredCard s) -> s.fdp().getVisibilityUpdatedAt() != null ? s.fdp().getVisibilityUpdatedAt() : s.fdp().getCreatedAt(),
                            Comparator.nullsLast(Comparator.reverseOrder()))
                    .thenComparing(s -> s.fdp().getId());
            case BEST_MATCH -> Comparator
                    .comparingInt(ScoredCard::intentPriority)
                    .thenComparing((ScoredCard s) -> s.card().getCompatibilityScore(), Comparator.nullsLast(Comparator.reverseOrder()))
                    .thenComparingInt(s -> -s.card().getComparedFactors())
                    .thenComparing(s -> s.fdp().getId());
        };
    }

    private BigDecimal effectiveBudgetSortVal(FlatmateMapper.ResolvedProfile r) {
        if (r.intent() == FlatmateIntent.HAS_FLAT && r.monthlyRent() != null) return r.monthlyRent();
        if (r.maxBudget() != null) return r.maxBudget();
        return r.minBudget();
    }

    private BatchContext loadBatchContext(List<UUID> userIds, List<FlatmateDiscoveryProfile> fdps) {
        List<UUID> uniqueIds = userIds.stream().filter(Objects::nonNull).distinct().toList();
        Map<UUID, UserProfile> upMap = new HashMap<>();
        userProfileRepository.findAllByUserIdInWithUser(uniqueIds).forEach(u -> upMap.put(u.getUser().getId(), u));

        Map<UUID, DiscoveryPreference> dpMap = new HashMap<>();
        discoveryPreferenceRepository.findAllByUserIdInWithLocalities(uniqueIds).forEach(d -> dpMap.put(d.getUser().getId(), d));

        Map<UUID, LifestylePreference> lpMap = new HashMap<>();
        lifestylePreferenceRepository.findAllByUserIdIn(uniqueIds).forEach(l -> lpMap.put(l.getUser().getId(), l));

        List<UUID> listingIds = fdps.stream()
                .map(FlatmateDiscoveryProfile::getLinkedListing)
                .filter(Objects::nonNull)
                .map(FlatListing::getId)
                .distinct()
                .toList();

        Map<UUID, FlatListing> listingMap = new HashMap<>();
        Map<UUID, FlatListingRevision> revMap = new HashMap<>();
        Map<UUID, String> coverMap = new HashMap<>();

        if (!listingIds.isEmpty()) {
            List<FlatListing> foundListings = listingRepository.findAllById(listingIds);
            List<UUID> revIds = new ArrayList<>();
            for (FlatListing l : foundListings) {
                listingMap.put(l.getId(), l);
                if (l.getStatus() == ListingStatus.ACTIVE && l.getPublishedRevisionId() != null) {
                    revIds.add(l.getPublishedRevisionId());
                }
            }
            if (!revIds.isEmpty()) {
                revisionRepository.findSummariesByIds(revIds).forEach(r -> revMap.put(r.getId(), r));
                for (ListingRevisionImage ri : revisionImageRepository.findAllByRevisionIdInWithImage(revIds)) {
                    if (ri.isCover() || !coverMap.containsKey(ri.getRevisionId())) {
                        coverMap.put(ri.getRevisionId(),
                                listingMapper.buildImageUrl(ri.getImage().getListing().getId(), ri.getImage().getId()));
                    }
                }
            }
        }
        return new BatchContext(upMap, dpMap, lpMap, listingMap, revMap, coverMap);
    }

    private FlatmateMapper.ResolvedProfile resolveSingle(UUID userId, FlatmateDiscoveryProfile fdp, BatchContext ctx) {
        FlatListing linked = (fdp != null && fdp.getLinkedListing() != null)
                ? ctx.listings.get(fdp.getLinkedListing().getId()) : null;
        FlatListingRevision rev = (linked != null && linked.getPublishedRevisionId() != null)
                ? ctx.revisions.get(linked.getPublishedRevisionId()) : null;
        String cover = rev != null ? ctx.covers.get(rev.getId()) : null;
        return mapper.resolve(fdp, ctx.userProfiles.get(userId), ctx.discoveryPrefs.get(userId),
                ctx.lifestylePrefs.get(userId), linked, rev, cover);
    }

    private Map<UUID, ConnectionRequest> buildRelationshipMap(UUID viewerId, List<UUID> peerIds) {
        if (peerIds.isEmpty()) return Map.of();
        Map<UUID, ConnectionRequest> map = new HashMap<>();
        for (ConnectionRequest c : connectionRequestRepository.findActiveRelationshipsWith(viewerId, peerIds)) {
            UUID peer = c.getSender().getId().equals(viewerId) ? c.getReceiver().getId() : c.getSender().getId();
            map.put(peer, c);
        }
        return map;
    }

    private record BatchContext(
            Map<UUID, UserProfile> userProfiles,
            Map<UUID, DiscoveryPreference> discoveryPrefs,
            Map<UUID, LifestylePreference> lifestylePrefs,
            Map<UUID, FlatListing> listings,
            Map<UUID, FlatListingRevision> revisions,
            Map<UUID, String> covers
    ) {
    }

    private record ScoredCard(
            FlatmateCardResponseDTO card,
            FlatmateMapper.ResolvedProfile resolved,
            FlatmateDiscoveryProfile fdp,
            int intentPriority
    ) {
    }
}
