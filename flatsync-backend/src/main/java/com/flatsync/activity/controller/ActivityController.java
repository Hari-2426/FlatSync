package com.flatsync.activity.controller;

import com.flatsync.activity.responsedtos.ActivityResponseDTO;
import com.flatsync.activity.service.ActivityService;
import com.flatsync.common.responsedtos.ApiResponseDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/activities")
@RequiredArgsConstructor
@Tag(name = "Activities", description = "Meaningful user activity timeline events")
@SecurityRequirement(name = "bearerAuth")
public class ActivityController {

    private final ActivityService activityService;

    @GetMapping("/recent")
    @Operation(summary = "Retrieve recent meaningful activities for the authenticated user")
    public ResponseEntity<ApiResponseDTO<List<ActivityResponseDTO>>> getRecent(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "5") int limit
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok(
                "Recent activities fetched",
                activityService.getRecentActivities(userId, limit)
        ));
    }
}
