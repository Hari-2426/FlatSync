package com.flatsync.savedflatmate.controller;

import com.flatsync.common.responsedtos.ApiResponseDTO;
import com.flatsync.flatmate.responsedtos.FlatmateCardResponseDTO;
import com.flatsync.savedflatmate.responsedtos.SavedFlatmateActionResponseDTO;
import com.flatsync.savedflatmate.service.SavedFlatmateService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/saved-flatmates")
@RequiredArgsConstructor
@Tag(name = "Saved Flatmates", description = "Shortlist flatmate profiles separately from saved property listings")
@SecurityRequirement(name = "bearerAuth")
public class SavedFlatmateController {

    private final SavedFlatmateService savedFlatmateService;

    @GetMapping
    @Operation(summary = "List saved flatmate profiles")
    public ResponseEntity<ApiResponseDTO<Map<String, Object>>> list(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        Page<FlatmateCardResponseDTO> res = savedFlatmateService.listSaved(userId, search, page, size);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("items", res.getContent());
        body.put("page", res.getNumber());
        body.put("size", res.getSize());
        body.put("totalElements", res.getTotalElements());
        body.put("totalPages", res.getTotalPages());
        body.put("hasNext", res.hasNext());
        return ResponseEntity.ok(ApiResponseDTO.ok("Saved flatmates fetched", body));
    }

    @GetMapping("/ids")
    @Operation(summary = "List saved flatmate profile IDs for cross-tab heart synchronization")
    public ResponseEntity<ApiResponseDTO<List<UUID>>> listIds(@AuthenticationPrincipal Jwt jwt) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Saved IDs fetched", savedFlatmateService.listSavedProfileIds(userId)));
    }

    @PutMapping("/{profileId}")
    @Operation(summary = "Idempotently save a visible flatmate profile")
    public ResponseEntity<ApiResponseDTO<SavedFlatmateActionResponseDTO>> save(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID profileId
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Profile saved", savedFlatmateService.save(userId, profileId)));
    }

    @DeleteMapping("/{profileId}")
    @Operation(summary = "Idempotently unsave a flatmate profile")
    public ResponseEntity<ApiResponseDTO<SavedFlatmateActionResponseDTO>> unsave(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID profileId
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Profile removed from saved", savedFlatmateService.unsave(userId, profileId)));
    }
}
