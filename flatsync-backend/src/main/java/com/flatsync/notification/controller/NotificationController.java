package com.flatsync.notification.controller;

import com.flatsync.common.responsedtos.ApiResponseDTO;
import com.flatsync.notification.enums.NotificationCategory;
import com.flatsync.notification.requestdtos.NotificationFilterRequestDTO;
import com.flatsync.notification.responsedtos.NotificationCountResponseDTO;
import com.flatsync.notification.responsedtos.NotificationPageResponseDTO;
import com.flatsync.notification.responsedtos.NotificationResponseDTO;
import com.flatsync.notification.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
@Tag(name = "Notifications", description = "Real-time in-app notifications with cursor pagination and grouping")
@SecurityRequirement(name = "bearerAuth")
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping
    @Operation(summary = "List paginated notifications newest-first with optional category and unread filters")
    public ResponseEntity<ApiResponseDTO<NotificationPageResponseDTO>> list(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) NotificationCategory category,
            @RequestParam(defaultValue = "false") boolean unreadOnly,
            @RequestParam(required = false) String cursor,
            @RequestParam(required = false) Integer limit
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        NotificationFilterRequestDTO filter = NotificationFilterRequestDTO.builder()
                .category(category)
                .unreadOnly(unreadOnly)
                .cursor(cursor)
                .limit(limit)
                .build();
        return ResponseEntity.ok(ApiResponseDTO.ok(
                "Notifications fetched",
                notificationService.getNotifications(userId, filter)
        ));
    }

    @GetMapping("/unread-count")
    @Operation(summary = "Retrieve unread notification counts overall and by category")
    public ResponseEntity<ApiResponseDTO<NotificationCountResponseDTO>> unreadCount(
            @AuthenticationPrincipal Jwt jwt
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok(
                "Unread count fetched",
                notificationService.getUnreadCount(userId)
        ));
    }

    @PatchMapping("/{notificationId}/read")
    @Operation(summary = "Mark a single notification as read (idempotent)")
    public ResponseEntity<ApiResponseDTO<NotificationResponseDTO>> markRead(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID notificationId
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok(
                "Notification marked as read",
                notificationService.markAsRead(userId, notificationId)
        ));
    }

    @PatchMapping("/read-all")
    @Operation(summary = "Mark all notifications created before this request as read")
    public ResponseEntity<ApiResponseDTO<Map<String, Integer>>> markAllRead(
            @AuthenticationPrincipal Jwt jwt
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        int updated = notificationService.markAllAsRead(userId);
        return ResponseEntity.ok(ApiResponseDTO.ok(
                "All notifications marked as read",
                Map.of("updatedCount", updated)
        ));
    }

    @DeleteMapping("/{notificationId}")
    @Operation(summary = "Soft-delete a notification owned by the authenticated user")
    public ResponseEntity<ApiResponseDTO<Void>> delete(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID notificationId
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        notificationService.deleteNotification(userId, notificationId);
        return ResponseEntity.ok(ApiResponseDTO.ok("Notification removed", null));
    }

    @DeleteMapping("/read")
    @Operation(summary = "Clear (soft-delete) all read notifications for the authenticated user")
    public ResponseEntity<ApiResponseDTO<Map<String, Integer>>> clearRead(
            @AuthenticationPrincipal Jwt jwt
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        int removed = notificationService.clearReadNotifications(userId);
        return ResponseEntity.ok(ApiResponseDTO.ok(
                "Read notifications cleared",
                Map.of("removedCount", removed)
        ));
    }
}
