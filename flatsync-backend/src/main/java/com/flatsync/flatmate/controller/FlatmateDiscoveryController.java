package com.flatsync.flatmate.controller;

import com.flatsync.common.responsedtos.ApiResponseDTO;
import com.flatsync.flatmate.enums.FlatmateIntent;
import com.flatsync.flatmate.enums.FlatmateSortType;
import com.flatsync.flatmate.requestdtos.FlatmateFilterRequestDTO;
import com.flatsync.flatmate.responsedtos.CompatibilityResponseDTO;
import com.flatsync.flatmate.responsedtos.FlatmateDetailsResponseDTO;
import com.flatsync.flatmate.responsedtos.FlatmateSearchResponseDTO;
import com.flatsync.flatmate.service.FlatmateDiscoveryService;
import com.flatsync.integration.fileupload.service.FileStorageService;
import com.flatsync.preference.enums.CleanlinessLevel;
import com.flatsync.preference.enums.DrinkingHabit;
import com.flatsync.preference.enums.FoodPreference;
import com.flatsync.preference.enums.PetPreference;
import com.flatsync.preference.enums.RoomSharingPreference;
import com.flatsync.preference.enums.SleepSchedule;
import com.flatsync.preference.enums.SmokingHabit;
import com.flatsync.preference.enums.WorkingMode;
import com.flatsync.profile.enums.Occupation;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/api/v1/flatmates")
@RequiredArgsConstructor
@Tag(name = "Flatmate Discovery", description = "Privacy-safe flatmate discovery, weighted compatibility scoring, and visibility-checked avatars")
@SecurityRequirement(name = "bearerAuth")
public class FlatmateDiscoveryController {

    private final FlatmateDiscoveryService discoveryService;

    @GetMapping
    @Operation(summary = "Search and filter eligible visible flatmate profiles with global compatibility ranking")
    public ResponseEntity<ApiResponseDTO<FlatmateSearchResponseDTO>> search(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) List<String> localities,
            @RequestParam(required = false) FlatmateIntent intent,
            @RequestParam(required = false) BigDecimal minimumBudget,
            @RequestParam(required = false) BigDecimal maximumBudget,
            @RequestParam(required = false) RoomSharingPreference roomPreference,
            @RequestParam(required = false) Boolean availableNow,
            @RequestParam(required = false) Integer moveInWithinDays,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate moveInBy,
            @RequestParam(required = false) Occupation occupation,
            @RequestParam(required = false) FoodPreference foodPreference,
            @RequestParam(required = false) SmokingHabit smoking,
            @RequestParam(required = false) DrinkingHabit drinking,
            @RequestParam(required = false) CleanlinessLevel cleanliness,
            @RequestParam(required = false) SleepSchedule sleepSchedule,
            @RequestParam(required = false) PetPreference petPreference,
            @RequestParam(required = false) WorkingMode workingMode,
            @RequestParam(defaultValue = "BEST_MATCH") FlatmateSortType sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size
    ) {
        UUID viewerId = UUID.fromString(jwt.getSubject());
        FlatmateFilterRequestDTO filter = FlatmateFilterRequestDTO.builder()
                .search(search)
                .city(city)
                .localities(localities)
                .intent(intent)
                .minimumBudget(minimumBudget)
                .maximumBudget(maximumBudget)
                .roomPreference(roomPreference)
                .availableNow(availableNow)
                .moveInWithinDays(moveInWithinDays)
                .moveInBy(moveInBy)
                .occupation(occupation)
                .foodPreference(foodPreference)
                .smoking(smoking)
                .drinking(drinking)
                .cleanliness(cleanliness)
                .sleepSchedule(sleepSchedule)
                .petPreference(petPreference)
                .workingMode(workingMode)
                .sort(sort)
                .page(page)
                .size(size)
                .build();
        return ResponseEntity.ok(ApiResponseDTO.ok("Flatmates fetched", discoveryService.searchFlatmates(viewerId, filter)));
    }

    @GetMapping("/{profileId}")
    @Operation(summary = "Fetch privacy-safe flatmate profile details (enforces visibility & block checks)")
    public ResponseEntity<ApiResponseDTO<FlatmateDetailsResponseDTO>> getDetails(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID profileId
    ) {
        UUID viewerId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Profile fetched", discoveryService.getFlatmateDetails(viewerId, profileId)));
    }

    @GetMapping("/{profileId}/compatibility")
    @Operation(summary = "Fetch deterministic compatibility breakdown between current user and candidate")
    public ResponseEntity<ApiResponseDTO<CompatibilityResponseDTO>> getCompatibility(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID profileId
    ) {
        UUID viewerId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Compatibility fetched", discoveryService.getCompatibility(viewerId, profileId)));
    }

    @GetMapping("/{profileId}/avatar")
    @Operation(summary = "Fetch flatmate avatar enforcing visibility and block status")
    public ResponseEntity<Resource> getAvatar(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID profileId
    ) {
        UUID viewerId = UUID.fromString(jwt.getSubject());
        FileStorageService.LoadedFile loaded = discoveryService.loadVisibleAvatar(viewerId, profileId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(loaded.contentType()))
                .cacheControl(CacheControl.maxAge(30, TimeUnit.MINUTES).cachePrivate())
                .header("X-Content-Type-Options", "nosniff")
                .body(loaded.resource());
    }
}
