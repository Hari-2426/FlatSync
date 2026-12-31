package com.flatsync.admin.usermanagement.controller;

import com.flatsync.admin.usermanagement.requestdtos.ModerationReasonRequestDTO;
import com.flatsync.admin.usermanagement.requestdtos.SuspendUserRequestDTO;
import com.flatsync.admin.usermanagement.responsedtos.AdminUserDetailDTO;
import com.flatsync.admin.usermanagement.responsedtos.AdminUserRowDTO;
import com.flatsync.admin.usermanagement.service.AdminUserManagementService;
import com.flatsync.common.responsedtos.ApiResponseDTO;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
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
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/users")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
@Tag(name = "Admin — User Management", description = "Normal user account inspection and moderation (excludes platform admins)")
@SecurityRequirement(name = "bearerAuth")
public class AdminUserManagementController {

    private final AdminUserManagementService service;

    @GetMapping
    public ResponseEntity<ApiResponseDTO<Page<AdminUserRowDTO>>> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Boolean emailVerified,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant toDate,
            @RequestParam(defaultValue = "CREATED_DESC") String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size
    ) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore().cachePrivate())
                .body(ApiResponseDTO.ok("Users fetched",
                        service.listUsers(search, status, emailVerified, city, fromDate, toDate, sort, page, size)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponseDTO<AdminUserDetailDTO>> get(@PathVariable UUID id) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore().cachePrivate())
                .body(ApiResponseDTO.ok("User fetched", service.getUserDetail(id)));
    }

    @PostMapping("/{id}/warn")
    public ResponseEntity<ApiResponseDTO<Void>> warn(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @Valid @RequestBody ModerationReasonRequestDTO request
    ) {
        service.warnUser(UUID.fromString(jwt.getSubject()), id, request);
        return ResponseEntity.ok(ApiResponseDTO.ok("Warning issued", null));
    }

    @PostMapping("/{id}/suspend")
    public ResponseEntity<ApiResponseDTO<AdminUserDetailDTO>> suspend(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @Valid @RequestBody SuspendUserRequestDTO request
    ) {
        return ResponseEntity.ok(ApiResponseDTO.ok("User suspended",
                service.suspendUser(UUID.fromString(jwt.getSubject()), id, request)));
    }

    @PostMapping("/{id}/reactivate")
    public ResponseEntity<ApiResponseDTO<AdminUserDetailDTO>> reactivate(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @Valid @RequestBody ModerationReasonRequestDTO request
    ) {
        return ResponseEntity.ok(ApiResponseDTO.ok("User reactivated",
                service.reactivateUser(UUID.fromString(jwt.getSubject()), id, request)));
    }

    @PostMapping("/{id}/deactivate")
    public ResponseEntity<ApiResponseDTO<AdminUserDetailDTO>> deactivate(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @Valid @RequestBody ModerationReasonRequestDTO request
    ) {
        return ResponseEntity.ok(ApiResponseDTO.ok("User deactivated",
                service.deactivateUser(UUID.fromString(jwt.getSubject()), id, request)));
    }

    @PostMapping("/{id}/revoke-sessions")
    public ResponseEntity<ApiResponseDTO<Void>> revokeSessions(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id
    ) {
        service.revokeSessions(UUID.fromString(jwt.getSubject()), id);
        return ResponseEntity.ok(ApiResponseDTO.ok("Sessions revoked", null));
    }
}
