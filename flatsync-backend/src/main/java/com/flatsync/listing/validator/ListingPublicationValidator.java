package com.flatsync.listing.validator;

import com.flatsync.listing.constants.ListingConstants;
import com.flatsync.listing.entity.FlatListingRevision;
import com.flatsync.listing.entity.ListingLocation;
import com.flatsync.listing.entity.ListingPricing;
import com.flatsync.listing.entity.ListingRevisionImage;
import com.flatsync.listing.enums.BhkConfiguration;
import com.flatsync.listing.enums.ChargeType;
import com.flatsync.listing.enums.ListingType;
import com.flatsync.listing.responsedtos.ListingCompletionResponseDTO;
import com.flatsync.preference.enums.FurnishingPreference;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

@Component
public class ListingPublicationValidator {

    private static final Pattern INDIAN_PIN_PATTERN = Pattern.compile("^[1-9]\\d{5}$");

    /**
     * Generates a clean, readable default listing title when the owner has not
     * provided a custom title.
     */
    public String generateDefaultTitle(FlatListingRevision rev) {
        String bhkLabel = formatBhkLabel(rev.getBhkConfiguration());
        ListingLocation loc = rev.getLocation();
        String place = (loc != null && !isBlank(loc.getLocality()))
                ? loc.getLocality().trim()
                : (loc != null && !isBlank(loc.getCity()) ? loc.getCity().trim() : null);

        ListingType type = rev.getListingType();
        String base;
        if (type == ListingType.PRIVATE_ROOM) {
            base = bhkLabel != null ? "Private Room in a " + bhkLabel : "Private Room";
        } else if (type == ListingType.SHARED_ROOM) {
            base = bhkLabel != null ? "Shared Room in a " + bhkLabel : "Shared Room";
        } else {
            base = bhkLabel != null ? bhkLabel + " Flat" : "Apartment Flat";
        }

        return place != null ? base + " in " + place : base;
    }

    private String formatBhkLabel(BhkConfiguration bhk) {
        if (bhk == null) return null;
        return switch (bhk) {
            case RK_1 -> "1 RK";
            case BHK_1 -> "1 BHK";
            case BHK_2 -> "2 BHK";
            case BHK_3 -> "3 BHK";
            case BHK_4 -> "4 BHK";
            case BHK_5_PLUS -> "5+ BHK";
        };
    }

    public ListingCompletionResponseDTO evaluate(FlatListingRevision rev, List<ListingRevisionImage> images) {
        Map<String, List<String>> stepErrors = new LinkedHashMap<>();
        stepErrors.put("SPACE", new ArrayList<>());
        stepErrors.put("LOCATION_RENT", new ArrayList<>());
        stepErrors.put("PHOTOS", new ArrayList<>());

        // Step 1 — Space (essential fields only; property type, bathrooms, floor, area, description are optional)
        if (rev.getListingType() == null) {
            stepErrors.get("SPACE").add("Select a listing type.");
        }
        if (rev.getFurnishingStatus() == null || rev.getFurnishingStatus() == FurnishingPreference.FLEXIBLE) {
            stepErrors.get("SPACE").add("Select furnishing status.");
        }
        if (rev.getListingType() == ListingType.PRIVATE_ROOM || rev.getListingType() == ListingType.SHARED_ROOM) {
            if (rev.getVacancies() == null || rev.getVacancies() <= 0) {
                String unit = rev.getListingType() == ListingType.SHARED_ROOM ? "bed" : "room";
                stepErrors.get("SPACE").add("Available " + unit + " count must be at least 1.");
            }
        }
        if (rev.getBathrooms() != null && rev.getBathrooms() <= 0) {
            stepErrors.get("SPACE").add("Bathroom count must be at least 1.");
        }
        if (rev.getFloorNumber() != null && rev.getTotalFloors() != null && rev.getFloorNumber() > rev.getTotalFloors()) {
            stepErrors.get("SPACE").add("Floor number cannot exceed total floors.");
        }
        if (!rev.isAvailableImmediately() && rev.getAvailableFrom() == null) {
            stepErrors.get("SPACE").add("Pick an availability date or choose Now.");
        }
        if (!isBlank(rev.getListingTitle())) {
            String trimmed = rev.getListingTitle().trim();
            if (trimmed.length() < ListingConstants.TITLE_MIN_LENGTH || trimmed.length() > ListingConstants.TITLE_MAX_LENGTH) {
                stepErrors.get("SPACE").add("Listing title must be between 10 and 120 characters.");
            }
        }
        if (!isBlank(rev.getDescription()) && rev.getDescription().trim().length() > ListingConstants.DESCRIPTION_MAX_LENGTH) {
            stepErrors.get("SPACE").add("Description must be 2000 characters or fewer.");
        }

        // Step 2 — Location & Rent (state is optional; auto-filled on frontend when known)
        ListingLocation loc = rev.getLocation();
        if (loc == null || isBlank(loc.getCity())) {
            stepErrors.get("LOCATION_RENT").add("City is required.");
        }
        if (loc == null || isBlank(loc.getLocality())) {
            stepErrors.get("LOCATION_RENT").add("Locality is required.");
        }
        if (loc != null && !isBlank(loc.getPinCode())) {
            boolean isIndia = isBlank(loc.getCountry()) || "india".equalsIgnoreCase(loc.getCountry().trim());
            if (isIndia && !INDIAN_PIN_PATTERN.matcher(loc.getPinCode().trim()).matches()) {
                stepErrors.get("LOCATION_RENT").add("Enter a valid 6-digit Indian PIN code.");
            }
        }

        ListingPricing pricing = rev.getPricing();
        if (pricing == null || pricing.getPricingBasis() == null) {
            stepErrors.get("LOCATION_RENT").add("Rent basis is missing.");
        }
        if (pricing == null || pricing.getMonthlyRent() == null || pricing.getMonthlyRent().compareTo(BigDecimal.ZERO) <= 0) {
            stepErrors.get("LOCATION_RENT").add("Monthly rent must be greater than zero.");
        }
        if (pricing != null && pricing.getElectricityChargeType() == ChargeType.FIXED && pricing.getElectricityAmount() == null) {
            stepErrors.get("LOCATION_RENT").add("Enter fixed monthly electricity amount.");
        }
        if (pricing != null && pricing.getWaterChargeType() == ChargeType.FIXED && pricing.getWaterAmount() == null) {
            stepErrors.get("LOCATION_RENT").add("Enter fixed monthly water amount.");
        }

        // Step 4 — Photos
        int photoCount = images == null ? 0 : images.size();
        boolean hasCover = images != null && images.stream().anyMatch(ListingRevisionImage::isCover);
        if (photoCount < ListingConstants.MIN_IMAGES_FOR_PUBLISH) {
            stepErrors.get("PHOTOS").add("Upload at least " + ListingConstants.MIN_IMAGES_FOR_PUBLISH + " photos.");
        }
        if (photoCount > 0 && !hasCover) {
            stepErrors.get("PHOTOS").add("Select a cover photograph.");
        }

        boolean spaceOk = stepErrors.get("SPACE").isEmpty();
        boolean locRentOk = stepErrors.get("LOCATION_RENT").isEmpty();
        boolean photosOk = stepErrors.get("PHOTOS").isEmpty();
        boolean amenitiesDone = rev.getAmenities() != null && !rev.getAmenities().isEmpty();
        boolean prefsDone = rev.getPreference() != null && (
                !isBlank(rev.getPreference().getOccupationPreference())
                        || !isBlank(rev.getPreference().getFoodPreference())
                        || !isBlank(rev.getPreference().getSmokingPolicy())
                        || !isBlank(rev.getPreference().getDrinkingPolicy())
                        || !isBlank(rev.getPreference().getPetPolicy())
                        || !isBlank(rev.getPreference().getGuestPolicy())
                        || !isBlank(rev.getPreference().getCleanlinessPreference())
                        || !isBlank(rev.getPreference().getSleepSchedule())
                        || !isBlank(rev.getPreference().getHouseRules())
        );
        boolean featuresDone = amenitiesDone || prefsDone;
        boolean readyToPublish = spaceOk && locRentOk && photosOk;

        Map<String, Boolean> stepCompletion = new LinkedHashMap<>();
        stepCompletion.put("SPACE", spaceOk);
        stepCompletion.put("LOCATION_RENT", locRentOk);
        stepCompletion.put("FEATURES", featuresDone);
        stepCompletion.put("PHOTOS", photosOk);
        stepCompletion.put("REVIEW", readyToPublish);

        int completedRequired = (spaceOk ? 1 : 0) + (locRentOk ? 1 : 0) + (photosOk ? 1 : 0);
        int percentage = (completedRequired * 30) + (featuresDone ? 10 : 0);

        List<ListingCompletionResponseDTO.ChecklistItemDTO> checklist = List.of(
                ListingCompletionResponseDTO.ChecklistItemDTO.builder()
                        .step("SPACE").label("Space details")
                        .complete(spaceOk).required(true)
                        .message(spaceOk ? "Ready" : stepErrors.get("SPACE").get(0))
                        .build(),
                ListingCompletionResponseDTO.ChecklistItemDTO.builder()
                        .step("LOCATION_RENT").label("Location & rent")
                        .complete(locRentOk).required(true)
                        .message(locRentOk ? "Ready" : stepErrors.get("LOCATION_RENT").get(0))
                        .build(),
                ListingCompletionResponseDTO.ChecklistItemDTO.builder()
                        .step("PHOTOS").label("At least 3 photos")
                        .complete(photosOk).required(true)
                        .message(photosOk ? "Ready" : stepErrors.get("PHOTOS").get(0))
                        .build(),
                ListingCompletionResponseDTO.ChecklistItemDTO.builder()
                        .step("FEATURES").label("Amenities & preferences (optional)")
                        .complete(featuresDone).required(false)
                        .message(featuresDone ? "Added" : "Optional")
                        .build()
        );

        return ListingCompletionResponseDTO.builder()
                .percentage(Math.min(100, percentage))
                .readyToPublish(readyToPublish)
                .stepCompletion(stepCompletion)
                .stepErrors(stepErrors)
                .checklist(checklist)
                .build();
    }

    private boolean isBlank(String val) {
        return val == null || val.isBlank();
    }
}
