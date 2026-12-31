package com.flatsync.user.controller;

import com.flatsync.common.constants.AppConstants;
import com.flatsync.common.responsedtos.ApiResponseDTO;
import com.flatsync.user.responsedtos.UserResponseDTO;
import com.flatsync.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping(AppConstants.USERS_BASE)
@RequiredArgsConstructor
@Tag(name = "Users", description = "Authenticated user account endpoints")
public class UserController {

    private final UserService userService;

    @GetMapping("/me")
    @Operation(
            summary = "Get current authenticated user",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    public ResponseEntity<ApiResponseDTO<UserResponseDTO>> getCurrentUser(@AuthenticationPrincipal Jwt jwt) {
        UUID userId = UUID.fromString(jwt.getSubject());
        UserResponseDTO profile = userService.getCurrentUser(userId);
        return ResponseEntity.ok(ApiResponseDTO.ok("User profile fetched successfully", profile));
    }
}
