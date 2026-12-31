package com.flatsync.profile.controller;

import com.flatsync.common.constants.AppConstants;
import com.flatsync.common.responsedtos.ApiResponseDTO;
import com.flatsync.profile.requestdtos.UpdateAddressRequestDTO;
import com.flatsync.profile.requestdtos.UpdatePersonalInfoRequestDTO;
import com.flatsync.profile.requestdtos.UpdatePurposeRequestDTO;
import com.flatsync.profile.responsedtos.AddressResponseDTO;
import com.flatsync.profile.responsedtos.PersonalInfoResponseDTO;
import com.flatsync.profile.responsedtos.ProfileCompletionResponseDTO;
import com.flatsync.profile.responsedtos.ProfilePictureResponseDTO;
import com.flatsync.profile.responsedtos.ProfileResponseDTO;
import com.flatsync.profile.responsedtos.PurposeResponseDTO;
import com.flatsync.profile.service.ProfileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@RestController
@RequestMapping(AppConstants.API_V1 + "/profile")
@RequiredArgsConstructor
@Tag(name = "Profile", description = "Self-service user profile, purposes, avatar upload, and completion tracking")
@SecurityRequirement(name = "bearerAuth")
public class ProfileController {

    private final ProfileService profileService;

    @GetMapping("/me")
    @Operation(summary = "Fetch the authenticated user's complete profile, preferences, and completion stats")
    public ResponseEntity<ApiResponseDTO<ProfileResponseDTO>> getMyProfile(@AuthenticationPrincipal Jwt jwt) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Profile fetched successfully", profileService.getMyProfile(userId)));
    }

    @PutMapping("/personal-info")
    @Operation(summary = "Update personal information (email remains read-only)")
    public ResponseEntity<ApiResponseDTO<PersonalInfoResponseDTO>> updatePersonalInfo(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody UpdatePersonalInfoRequestDTO request
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        PersonalInfoResponseDTO updated = profileService.updatePersonalInfo(userId, request);
        return ResponseEntity.ok(ApiResponseDTO.ok("Personal information saved", updated));
    }

    @PutMapping("/address")
    @Operation(summary = "Update residential address information (private; reuses currentCity)")
    public ResponseEntity<ApiResponseDTO<AddressResponseDTO>> updateAddress(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody UpdateAddressRequestDTO request
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        AddressResponseDTO updated = profileService.updateAddress(userId, request);
        return ResponseEntity.ok(ApiResponseDTO.ok("Address information saved", updated));
    }

    @GetMapping("/purposes")
    @Operation(summary = "Fetch the user's selected FlatSync purposes")
    public ResponseEntity<ApiResponseDTO<PurposeResponseDTO>> getPurposes(@AuthenticationPrincipal Jwt jwt) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Purposes fetched successfully", profileService.getPurposes(userId)));
    }

    @PutMapping("/purposes")
    @Operation(summary = "Update the user's selected FlatSync purposes")
    public ResponseEntity<ApiResponseDTO<PurposeResponseDTO>> updatePurposes(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody UpdatePurposeRequestDTO request
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Purposes updated successfully", profileService.updatePurposes(userId, request)));
    }

    @PostMapping(value = "/picture", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload or replace profile picture (JPG/JPEG/PNG/WebP, max 5MB)")
    public ResponseEntity<ApiResponseDTO<ProfilePictureResponseDTO>> uploadPicture(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam("file") MultipartFile file
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Profile picture updated", profileService.uploadProfilePicture(userId, file)));
    }

    @DeleteMapping("/picture")
    @Operation(summary = "Remove profile picture and revert to initials avatar")
    public ResponseEntity<ApiResponseDTO<Void>> deletePicture(@AuthenticationPrincipal Jwt jwt) {
        UUID userId = UUID.fromString(jwt.getSubject());
        profileService.deleteProfilePicture(userId);
        return ResponseEntity.ok(ApiResponseDTO.ok("Profile picture removed"));
    }

    @GetMapping("/completion")
    @Operation(summary = "Calculate normalized profile completion percentage and suggestions")
    public ResponseEntity<ApiResponseDTO<ProfileCompletionResponseDTO>> getCompletion(@AuthenticationPrincipal Jwt jwt) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Profile completion fetched", profileService.calculateCompletion(userId)));
    }
}
