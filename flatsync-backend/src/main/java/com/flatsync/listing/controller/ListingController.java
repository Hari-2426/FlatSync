package com.flatsync.listing.controller;

import com.flatsync.common.responsedtos.ApiResponseDTO;
import com.flatsync.listing.constants.ListingConstants;
import com.flatsync.listing.enums.ListingStatus;
import com.flatsync.listing.requestdtos.CreateListingDraftRequestDTO;
import com.flatsync.listing.requestdtos.PublishListingRequestDTO;
import com.flatsync.listing.requestdtos.UpdateListingAmenitiesRequestDTO;
import com.flatsync.listing.requestdtos.UpdateListingLocationRequestDTO;
import com.flatsync.listing.requestdtos.UpdateListingPreferencesRequestDTO;
import com.flatsync.listing.requestdtos.UpdateListingPricingRequestDTO;
import com.flatsync.listing.requestdtos.UpdateListingProgressRequestDTO;
import com.flatsync.listing.requestdtos.UpdateListingStatusRequestDTO;
import com.flatsync.listing.requestdtos.UpdatePropertyDetailsRequestDTO;
import com.flatsync.listing.responsedtos.ListingCompletionResponseDTO;
import com.flatsync.listing.responsedtos.ListingDraftResponseDTO;
import com.flatsync.listing.responsedtos.ListingPreviewResponseDTO;
import com.flatsync.listing.responsedtos.ListingPublicationResponseDTO;
import com.flatsync.listing.responsedtos.MyListingsPageResponseDTO;
import com.flatsync.listing.service.ListingDraftService;
import com.flatsync.listing.service.ListingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping(ListingConstants.LISTINGS_BASE)
@RequiredArgsConstructor
@Tag(name = "Flat Listings", description = "5-step listing creation, draft auto-save, revision editing, preview, publication, and lifecycle management")
@SecurityRequirement(name = "bearerAuth")
public class ListingController {

    private final ListingDraftService draftService;
    private final ListingService listingService;

    @PostMapping("/drafts")
    @Operation(summary = "Create a new property listing draft")
    public ResponseEntity<ApiResponseDTO<ListingDraftResponseDTO>> createDraft(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody(required = false) CreateListingDraftRequestDTO request
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        ListingDraftResponseDTO created = draftService.createDraft(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponseDTO.ok("Listing draft created", created));
    }

    @GetMapping("/{listingId}/draft")
    @Operation(summary = "Fetch the editable draft revision of an owned listing")
    public ResponseEntity<ApiResponseDTO<ListingDraftResponseDTO>> getDraft(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID listingId
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Draft fetched", draftService.getDraft(userId, listingId)));
    }

    @PutMapping("/{listingId}/property")
    @Operation(summary = "Save Step 1 property details to the draft revision")
    public ResponseEntity<ApiResponseDTO<ListingDraftResponseDTO>> updateProperty(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID listingId,
            @Valid @RequestBody UpdatePropertyDetailsRequestDTO request
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Property details saved",
                draftService.updatePropertyDetails(userId, listingId, request)));
    }

    @PutMapping("/{listingId}/location")
    @Operation(summary = "Save Step 2 location details (private fields stored securely)")
    public ResponseEntity<ApiResponseDTO<ListingDraftResponseDTO>> updateLocation(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID listingId,
            @Valid @RequestBody UpdateListingLocationRequestDTO request
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Location saved",
                draftService.updateLocation(userId, listingId, request)));
    }

    @PutMapping("/{listingId}/pricing")
    @Operation(summary = "Save Step 3 rent & pricing details (server computes totals)")
    public ResponseEntity<ApiResponseDTO<ListingDraftResponseDTO>> updatePricing(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID listingId,
            @Valid @RequestBody UpdateListingPricingRequestDTO request
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Pricing saved",
                draftService.updatePricing(userId, listingId, request)));
    }

    @PutMapping("/{listingId}/amenities")
    @Operation(summary = "Save Step 4 selected amenity codes")
    public ResponseEntity<ApiResponseDTO<ListingDraftResponseDTO>> updateAmenities(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID listingId,
            @Valid @RequestBody UpdateListingAmenitiesRequestDTO request
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Amenities saved",
                draftService.updateAmenities(userId, listingId, request)));
    }

    @PutMapping("/{listingId}/preferences")
    @Operation(summary = "Save Step 5 flatmate preferences & house rules")
    public ResponseEntity<ApiResponseDTO<ListingDraftResponseDTO>> updatePreferences(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID listingId,
            @Valid @RequestBody UpdateListingPreferencesRequestDTO request
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Preferences saved",
                draftService.updatePreferences(userId, listingId, request)));
    }

    @PatchMapping("/{listingId}/progress")
    @Operation(summary = "Update the last visited step for draft resumption")
    public ResponseEntity<ApiResponseDTO<ListingDraftResponseDTO>> updateProgress(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID listingId,
            @Valid @RequestBody UpdateListingProgressRequestDTO request
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Progress updated",
                draftService.updateProgress(userId, listingId, request)));
    }

    @GetMapping("/{listingId}/completion")
    @Operation(summary = "Retrieve completion percentage, step errors, and publication checklist")
    public ResponseEntity<ApiResponseDTO<ListingCompletionResponseDTO>> getCompletion(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID listingId
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Completion evaluated",
                draftService.getCompletion(userId, listingId)));
    }

    @PostMapping("/{listingId}/revisions")
    @Operation(summary = "Create or fetch an isolated draft revision to edit a published listing safely")
    public ResponseEntity<ApiResponseDTO<ListingDraftResponseDTO>> startEditRevision(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID listingId
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Edit revision ready",
                draftService.startEditRevision(userId, listingId)));
    }

    @DeleteMapping("/{listingId}/draft")
    @Operation(summary = "Discard pending draft edits without affecting the published revision")
    public ResponseEntity<ApiResponseDTO<Void>> discardPendingDraft(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID listingId
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        draftService.discardPendingDraft(userId, listingId);
        return ResponseEntity.ok(ApiResponseDTO.ok("Pending edits discarded"));
    }

    @GetMapping("/{listingId}/preview")
    @Operation(summary = "Retrieve safe listing preview (private address & contact excluded)")
    public ResponseEntity<ApiResponseDTO<ListingPreviewResponseDTO>> getPreview(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID listingId,
            @RequestParam(defaultValue = "true") boolean draft
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Preview fetched",
                listingService.getOwnerPreview(userId, listingId, draft)));
    }

    @PostMapping("/{listingId}/publish")
    @Operation(summary = "Validate and publish a draft listing or promote an edited revision atomically")
    public ResponseEntity<ApiResponseDTO<ListingPublicationResponseDTO>> publish(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID listingId,
            @Valid @RequestBody PublishListingRequestDTO request
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Your flat is now listed!",
                listingService.publishListing(userId, listingId, request)));
    }

    @GetMapping("/me")
    @Operation(summary = "Retrieve authenticated owner's paginated listings with real status counts")
    public ResponseEntity<ApiResponseDTO<MyListingsPageResponseDTO>> getMyListings(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) ListingStatus status,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "updated") String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Listings fetched",
                listingService.getMyListings(userId, status, search, sort, page, size)));
    }

    @GetMapping("/{listingId}")
    @Operation(summary = "Retrieve authorized listing details (owner preview)")
    public ResponseEntity<ApiResponseDTO<ListingPreviewResponseDTO>> getListing(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID listingId
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Listing fetched",
                listingService.getOwnerPreview(userId, listingId, false)));
    }

    @PatchMapping("/{listingId}/status")
    @Operation(summary = "Transition listing lifecycle status (ACTIVE, PAUSED, OCCUPIED, EXPIRED, REMOVED)")
    public ResponseEntity<ApiResponseDTO<ListingPreviewResponseDTO>> updateStatus(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID listingId,
            @Valid @RequestBody UpdateListingStatusRequestDTO request
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Listing status updated",
                listingService.updateListingStatus(userId, listingId, request)));
    }

    @DeleteMapping("/{listingId}")
    @Operation(summary = "Soft-remove a listing or draft")
    public ResponseEntity<ApiResponseDTO<Void>> removeListing(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID listingId
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        listingService.removeListing(userId, listingId);
        return ResponseEntity.ok(ApiResponseDTO.ok("Listing removed"));
    }
}
