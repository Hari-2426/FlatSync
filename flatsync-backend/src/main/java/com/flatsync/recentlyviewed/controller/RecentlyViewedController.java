package com.flatsync.recentlyviewed.controller;

import com.flatsync.common.responsedtos.ApiResponseDTO;
import com.flatsync.recentlyviewed.responsedtos.RecentlyViewedResponseDTO;
import com.flatsync.recentlyviewed.service.RecentlyViewedListingService;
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
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/recently-viewed")
@RequiredArgsConstructor
@Tag(name = "Recently Viewed", description = "PostgreSQL-backed recently viewed property history (max 20 per user)")
@SecurityRequirement(name = "bearerAuth")
public class RecentlyViewedController {

    private final RecentlyViewedListingService recentlyViewedService;

    @GetMapping
    @Operation(summary = "Retrieve paginated active recently viewed properties ordered by lastViewedAt DESC")
    public ResponseEntity<ApiResponseDTO<Map<String, Object>>> getRecent(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        Page<RecentlyViewedResponseDTO> res = recentlyViewedService.getRecentPage(userId, page, size);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("items", res.getContent());
        body.put("page", res.getNumber());
        body.put("size", res.getSize());
        body.put("totalElements", res.getTotalElements());
        body.put("totalPages", res.getTotalPages());
        body.put("hasNext", res.hasNext());
        return ResponseEntity.ok(ApiResponseDTO.ok("Recently viewed properties fetched", body));
    }

    @PostMapping("/{listingId}")
    @Operation(summary = "Idempotently record a property view for an eligible active non-owned listing")
    public ResponseEntity<ApiResponseDTO<Void>> recordView(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID listingId
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        recentlyViewedService.recordView(userId, listingId);
        return ResponseEntity.ok(ApiResponseDTO.ok("Property view recorded"));
    }

    @DeleteMapping("/{listingId}")
    @Operation(summary = "Remove a single listing from recently viewed history")
    public ResponseEntity<ApiResponseDTO<Void>> removeOne(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID listingId
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        recentlyViewedService.removeOne(userId, listingId);
        return ResponseEntity.ok(ApiResponseDTO.ok("Property removed from history"));
    }

    @DeleteMapping
    @Operation(summary = "Clear all recently viewed property history for the authenticated user")
    public ResponseEntity<ApiResponseDTO<Void>> clearAll(@AuthenticationPrincipal Jwt jwt) {
        UUID userId = UUID.fromString(jwt.getSubject());
        recentlyViewedService.clearAll(userId);
        return ResponseEntity.ok(ApiResponseDTO.ok("Viewing history cleared"));
    }
}
