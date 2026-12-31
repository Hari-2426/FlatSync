package com.flatsync.listing.controller;

import com.flatsync.common.responsedtos.ApiResponseDTO;
import com.flatsync.integration.fileupload.service.FileStorageService;
import com.flatsync.listing.constants.ListingConstants;
import com.flatsync.listing.requestdtos.ReorderListingImagesRequestDTO;
import com.flatsync.listing.responsedtos.ListingImageResponseDTO;
import com.flatsync.listing.service.ListingImageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping(ListingConstants.LISTINGS_BASE + "/{listingId}/images")
@RequiredArgsConstructor
@Tag(name = "Listing Images", description = "Secure upload, ordering, cover selection, retrieval, and removal of property photographs")
@SecurityRequirement(name = "bearerAuth")
public class ListingImageController {

    private final ListingImageService imageService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload a property photograph (JPEG/PNG/WebP, max 5MB, max 10 photos)")
    public ResponseEntity<ApiResponseDTO<ListingImageResponseDTO>> upload(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID listingId,
            @RequestParam("file") MultipartFile file
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        ListingImageResponseDTO uploaded = imageService.uploadImage(userId, listingId, file);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponseDTO.ok("Photo uploaded", uploaded));
    }

    @GetMapping("/{imageId}")
    @Operation(summary = "Retrieve an authorized listing photograph")
    public ResponseEntity<Resource> download(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID listingId,
            @PathVariable UUID imageId
    ) {
        UUID viewerId = jwt == null ? null : UUID.fromString(jwt.getSubject());
        FileStorageService.LoadedFile loaded = imageService.loadImageForViewer(viewerId, listingId, imageId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(loaded.contentType()))
                .header("X-Content-Type-Options", "nosniff")
                .cacheControl(CacheControl.maxAge(Duration.ofMinutes(15)).cachePrivate())
                .body(loaded.resource());
    }

    @PutMapping("/{imageId}/cover")
    @Operation(summary = "Mark a photograph as the cover image for the editable revision")
    public ResponseEntity<ApiResponseDTO<List<ListingImageResponseDTO>>> setCover(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID listingId,
            @PathVariable UUID imageId
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Cover photo updated",
                imageService.setCoverImage(userId, listingId, imageId)));
    }

    @PutMapping("/order")
    @Operation(summary = "Reorder photographs for the editable revision")
    public ResponseEntity<ApiResponseDTO<List<ListingImageResponseDTO>>> reorder(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID listingId,
            @Valid @RequestBody ReorderListingImagesRequestDTO request
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Photo order updated",
                imageService.reorderImages(userId, listingId, request)));
    }

    @DeleteMapping("/{imageId}")
    @Operation(summary = "Remove a photograph from the editable revision (auto-reassigns cover if needed)")
    public ResponseEntity<ApiResponseDTO<List<ListingImageResponseDTO>>> remove(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID listingId,
            @PathVariable UUID imageId
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Photo removed",
                imageService.deleteImage(userId, listingId, imageId)));
    }
}
