package com.flatsync.admin.configuration.controller;

import com.flatsync.admin.configuration.requestdtos.UpdatePlatformSettingRequestDTO;
import com.flatsync.admin.configuration.responsedtos.PlatformSettingResponseDTO;
import com.flatsync.admin.configuration.service.PlatformSettingService;
import com.flatsync.common.responsedtos.ApiResponseDTO;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/settings")
@RequiredArgsConstructor
@PreAuthorize("hasRole('SUPER_ADMIN')")
@Tag(name = "Admin — Platform Settings", description = "Controlled operational platform configuration (SUPER_ADMIN only)")
@SecurityRequirement(name = "bearerAuth")
public class PlatformSettingController {

    private final PlatformSettingService settingService;

    @GetMapping
    public ResponseEntity<ApiResponseDTO<List<PlatformSettingResponseDTO>>> list() {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore().cachePrivate())
                .body(ApiResponseDTO.ok("Platform settings fetched", settingService.listAll()));
    }

    @PutMapping("/{key}")
    public ResponseEntity<ApiResponseDTO<PlatformSettingResponseDTO>> update(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String key,
            @Valid @RequestBody UpdatePlatformSettingRequestDTO request
    ) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Setting updated",
                settingService.update(UUID.fromString(jwt.getSubject()), key, request)));
    }
}
