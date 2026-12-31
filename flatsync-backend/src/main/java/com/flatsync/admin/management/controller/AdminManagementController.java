package com.flatsync.admin.management.controller;

import com.flatsync.admin.management.requestdtos.AdminReasonRequestDTO;
import com.flatsync.admin.management.requestdtos.CreateAdminRequestDTO;
import com.flatsync.admin.management.responsedtos.AdminAccountResponseDTO;
import com.flatsync.admin.management.service.AdminManagementService;
import com.flatsync.common.responsedtos.ApiResponseDTO;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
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

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/administrators")
@RequiredArgsConstructor
@PreAuthorize("hasRole('SUPER_ADMIN')")
@Tag(name = "Admin — Administrator Management", description = "SUPER_ADMIN only administrator lifecycle and invitations")
@SecurityRequirement(name = "bearerAuth")
public class AdminManagementController {

    private final AdminManagementService service;

    @GetMapping
    public ResponseEntity<ApiResponseDTO<Page<AdminAccountResponseDTO>>> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size
    ) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore().cachePrivate())
                .body(ApiResponseDTO.ok("Administrators fetched", service.listAdministrators(search, status, page, size)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponseDTO<AdminAccountResponseDTO>> get(@PathVariable UUID id) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore().cachePrivate())
                .body(ApiResponseDTO.ok("Administrator fetched", service.getAdministrator(id)));
    }

    @PostMapping
    public ResponseEntity<ApiResponseDTO<AdminAccountResponseDTO>> create(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateAdminRequestDTO request
    ) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Administrator invitation sent successfully.",
                service.createAdministrator(UUID.fromString(jwt.getSubject()), request)));
    }

    @PostMapping("/{id}/resend-invitation")
    public ResponseEntity<ApiResponseDTO<AdminAccountResponseDTO>> resend(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id
    ) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Invitation resent",
                service.resendInvitation(UUID.fromString(jwt.getSubject()), id)));
    }

    @PostMapping("/{id}/revoke-invitation")
    public ResponseEntity<ApiResponseDTO<Void>> revokeInvitation(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id
    ) {
        service.revokeInvitation(UUID.fromString(jwt.getSubject()), id);
        return ResponseEntity.ok(ApiResponseDTO.ok("Invitation revoked", null));
    }

    @PostMapping("/{id}/suspend")
    public ResponseEntity<ApiResponseDTO<AdminAccountResponseDTO>> suspend(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @Valid @RequestBody AdminReasonRequestDTO request
    ) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Administrator suspended",
                service.suspendAdministrator(UUID.fromString(jwt.getSubject()), id, request)));
    }

    @PostMapping("/{id}/reactivate")
    public ResponseEntity<ApiResponseDTO<AdminAccountResponseDTO>> reactivate(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id
    ) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Administrator reactivated",
                service.reactivateAdministrator(UUID.fromString(jwt.getSubject()), id)));
    }

    @PostMapping("/{id}/revoke-sessions")
    public ResponseEntity<ApiResponseDTO<Void>> revokeSessions(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id
    ) {
        service.revokeSessions(UUID.fromString(jwt.getSubject()), id);
        return ResponseEntity.ok(ApiResponseDTO.ok("Active sessions revoked", null));
    }

    @PostMapping("/{id}/deactivate")
    public ResponseEntity<ApiResponseDTO<AdminAccountResponseDTO>> deactivate(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @Valid @RequestBody AdminReasonRequestDTO request
    ) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Administrator deactivated",
                service.deactivateAdministrator(UUID.fromString(jwt.getSubject()), id, request)));
    }
}
