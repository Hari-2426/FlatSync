package com.flatsync.admin.audit.controller;

import com.flatsync.admin.audit.responsedtos.AdminAuditLogResponseDTO;
import com.flatsync.admin.audit.service.AdminAuditService;
import com.flatsync.common.responsedtos.ApiResponseDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
@Tag(name = "Admin — Audit Logs", description = "Append-only administrative audit logs (complete view Super Admin only)")
@SecurityRequirement(name = "bearerAuth")
public class AdminAuditController {

    private final AdminAuditService auditService;

    @GetMapping("/audit-logs")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Operation(summary = "Search complete append-only administrative audit logs (SUPER_ADMIN only)")
    public ResponseEntity<ApiResponseDTO<Page<AdminAuditLogResponseDTO>>> searchLogs(
            @RequestParam(required = false) UUID adminId,
            @RequestParam(required = false) String actionType,
            @RequestParam(required = false) String targetType,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant fromTs,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant toTs,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size
    ) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore().cachePrivate())
                .body(ApiResponseDTO.ok("Audit logs fetched",
                        auditService.searchLogs(adminId, actionType, targetType, fromTs, toTs, page, size)));
    }

    @GetMapping("/audit-logs/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<ApiResponseDTO<AdminAuditLogResponseDTO>> getLog(@PathVariable UUID id) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore().cachePrivate())
                .body(ApiResponseDTO.ok("Audit log fetched", auditService.getLogById(id)));
    }

    @GetMapping("/activity/me")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public ResponseEntity<ApiResponseDTO<Page<AdminAuditLogResponseDTO>>> getMyActivity(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size
    ) {
        UUID adminId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore().cachePrivate())
                .body(ApiResponseDTO.ok("Activity fetched", auditService.getMyActivity(adminId, page, size)));
    }
}
