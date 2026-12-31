package com.flatsync.admin.notifications.controller;

import com.flatsync.admin.notifications.entity.AdminNotification;
import com.flatsync.admin.notifications.repository.AdminNotificationRepository;
import com.flatsync.common.responsedtos.ApiResponseDTO;
import com.flatsync.exception.ForbiddenException;
import com.flatsync.exception.ResourceNotFoundException;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/notifications")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
@Tag(name = "Admin — Notifications", description = "Isolated administrator-only notifications")
@SecurityRequirement(name = "bearerAuth")
public class AdminNotificationController {

    private final AdminNotificationRepository repository;

    @GetMapping
    public ResponseEntity<ApiResponseDTO<Map<String, Object>>> list(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        UUID adminId = UUID.fromString(jwt.getSubject());
        Page<AdminNotification> p = repository.findByAdministratorIdOrderByCreatedAtDesc(
                adminId, PageRequest.of(Math.max(0, page), Math.min(50, Math.max(1, size))));
        long unread = repository.countByAdministratorIdAndReadFalse(adminId);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore().cachePrivate())
                .body(ApiResponseDTO.ok("Notifications fetched", Map.of(
                        "items", p.getContent(),
                        "totalElements", p.getTotalElements(),
                        "unreadCount", unread
                )));
    }

    @PatchMapping("/{id}/read")
    @Transactional
    public ResponseEntity<ApiResponseDTO<Void>> markRead(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        UUID adminId = UUID.fromString(jwt.getSubject());
        AdminNotification n = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("NOTIF_NOT_FOUND", "Notification not found."));
        if (!n.getAdministratorId().equals(adminId)) {
            throw new ForbiddenException("FORBIDDEN", "Access denied.");
        }
        if (!n.isRead()) {
            n.setRead(true);
            n.setReadAt(Instant.now());
            repository.save(n);
        }
        return ResponseEntity.ok(ApiResponseDTO.ok("Marked as read", null));
    }

    @PostMapping("/read-all")
    @Transactional
    public ResponseEntity<ApiResponseDTO<Void>> markAllRead(@AuthenticationPrincipal Jwt jwt) {
        repository.markAllRead(UUID.fromString(jwt.getSubject()), Instant.now());
        return ResponseEntity.ok(ApiResponseDTO.ok("All marked as read", null));
    }
}
