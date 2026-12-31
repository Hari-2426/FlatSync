package com.flatsync.notification.controller;

import com.flatsync.common.responsedtos.ApiResponseDTO;
import com.flatsync.notification.requestdtos.UpdateNotificationPreferenceRequestDTO;
import com.flatsync.notification.responsedtos.NotificationPreferenceResponseDTO;
import com.flatsync.notification.service.NotificationPreferenceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/notifications/preferences")
@RequiredArgsConstructor
@Tag(name = "Notification Preferences", description = "Manage per-user notification category and sound preferences")
@SecurityRequirement(name = "bearerAuth")
public class NotificationPreferenceController {

    private final NotificationPreferenceService preferenceService;

    @GetMapping
    @Operation(summary = "Retrieve notification preferences for the authenticated user")
    public ResponseEntity<ApiResponseDTO<NotificationPreferenceResponseDTO>> get(
            @AuthenticationPrincipal Jwt jwt
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok(
                "Notification preferences fetched",
                preferenceService.getPreferences(userId)
        ));
    }

    @PutMapping
    @Operation(summary = "Update notification preferences for the authenticated user")
    public ResponseEntity<ApiResponseDTO<NotificationPreferenceResponseDTO>> update(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody UpdateNotificationPreferenceRequestDTO request
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok(
                "Notification preferences updated",
                preferenceService.updatePreferences(userId, request)
        ));
    }
}
