package com.flatsync.discovery.mapper;

import com.flatsync.discovery.responsedtos.PropertyCardResponseDTO;
import com.flatsync.discovery.responsedtos.PropertyDetailsResponseDTO;
import com.flatsync.discovery.responsedtos.PropertyImageResponseDTO;
import com.flatsync.discovery.responsedtos.PropertyOwnerResponseDTO;
import com.flatsync.discovery.responsedtos.PropertyPricingResponseDTO;
import com.flatsync.listing.entity.Amenity;
import com.flatsync.listing.entity.FlatListing;
import com.flatsync.listing.entity.FlatListingRevision;
import com.flatsync.listing.entity.ListingLocation;
import com.flatsync.listing.entity.ListingPreference;
import com.flatsync.listing.entity.ListingRevisionImage;
import com.flatsync.listing.mapper.ListingMapper;
import com.flatsync.listing.responsedtos.ListingAmenityResponseDTO;
import com.flatsync.listing.responsedtos.ListingPreferencesResponseDTO;
import com.flatsync.listing.responsedtos.ListingPricingResponseDTO;
import com.flatsync.listing.service.ListingPricingService;
import com.flatsync.profile.entity.UserProfile;
import com.flatsync.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;

/**
 * Maps published listings to strictly public-facing discovery DTOs.
 * Reuses ListingPricingService so financial math stays 100% consistent with Feature 5.
 */
@Component
@RequiredArgsConstructor
public class PropertyDiscoveryMapper {

    private final ListingPricingService pricingService;
    private final ListingMapper listingMapper;

    public PropertyCardResponseDTO toCardDTO(
            FlatListing listing,
            FlatListingRevision rev,
            List<ListingRevisionImage> revImages,
            boolean saved,
            boolean ownedByCurrentUser
    ) {
        List<PropertyImageResponseDTO> imgs = mapImages(listing, revImages);
        String coverUrl = imgs.stream()
                .filter(PropertyImageResponseDTO::isCover)
                .map(PropertyImageResponseDTO::getUrl)
                .findFirst()
                .orElse(imgs.isEmpty() ? null : imgs.get(0).getUrl());

        ListingLocation loc = rev.getLocation();
        var pricing = rev.getPricing();
        boolean brokerageFree = pricing == null
                || pricing.getBrokerageCharges() == null
                || pricing.getBrokerageCharges().compareTo(BigDecimal.ZERO) == 0;

        return PropertyCardResponseDTO.builder()
                .listingId(listing.getId())
                .listingTitle(rev.getListingTitle())
                .listingType(rev.getListingType())
                .propertyType(rev.getPropertyType())
                .bhkConfiguration(rev.getBhkConfiguration())
                .furnishingStatus(rev.getFurnishingStatus())
                .vacancies(rev.getVacancies())
                .availableImmediately(rev.isAvailableImmediately())
                .availableFrom(rev.getAvailableFrom())
                .locality(loc == null ? null : loc.getLocality())
                .city(loc == null ? null : loc.getCity())
                .state(loc == null ? null : loc.getState())
                .monthlyRent(pricing == null ? null : pricing.getMonthlyRent())
                .pricingBasis(pricing == null ? null : pricing.getPricingBasis())
                .negotiable(pricing != null && pricing.isNegotiable())
                .brokerageFree(brokerageFree)
                .coverImageUrl(coverUrl)
                .images(imgs)
                .saved(saved)
                .ownedByCurrentUser(ownedByCurrentUser)
                .publishedAt(listing.getPublishedAt())
                .build();
    }

    public PropertyDetailsResponseDTO toDetailsDTO(
            FlatListing listing,
            FlatListingRevision rev,
            List<ListingRevisionImage> revImages,
            UserProfile ownerProfile,
            boolean saved,
            boolean ownedByCurrentUser
    ) {
        ListingLocation loc = rev.getLocation();
        ListingPricingResponseDTO calc = pricingService.toResponseWithTotals(rev.getPricing());
        PropertyPricingResponseDTO pricingDTO = calc == null ? null : PropertyPricingResponseDTO.builder()
                .pricingBasis(calc.getPricingBasis())
                .monthlyRent(calc.getMonthlyRent())
                .securityDeposit(calc.getSecurityDeposit())
                .maintenanceCharges(calc.getMaintenanceCharges())
                .brokerageCharges(calc.getBrokerageCharges())
                .electricityChargeType(calc.getElectricityChargeType())
                .electricityAmount(calc.getElectricityAmount())
                .waterChargeType(calc.getWaterChargeType())
                .waterAmount(calc.getWaterAmount())
                .otherCharges(calc.getOtherCharges())
                .negotiable(calc.isNegotiable())
                .minimumStayMonths(calc.getMinimumStayMonths())
                .noticePeriodDays(calc.getNoticePeriodDays())
                .estimatedMonthlyCost(calc.getEstimatedMonthlyCost())
                .estimatedMoveInCost(calc.getEstimatedMoveInCost())
                .hasUsageBasedCharges(calc.isHasUsageBasedCharges())
                .build();

        List<ListingAmenityResponseDTO> amenities = rev.getAmenities() == null ? List.of()
                : rev.getAmenities().stream()
                .sorted(Comparator.comparing(Amenity::getCategory).thenComparing(Amenity::getDisplayOrder))
                .map(listingMapper::toAmenityDTO)
                .toList();

        ListingPreference pref = rev.getPreference();
        ListingPreferencesResponseDTO prefDTO = pref == null ? null : ListingPreferencesResponseDTO.builder()
                .occupationPreference(pref.getOccupationPreference())
                .foodPreference(pref.getFoodPreference())
                .smokingPolicy(pref.getSmokingPolicy())
                .drinkingPolicy(pref.getDrinkingPolicy())
                .petPolicy(pref.getPetPolicy())
                .guestPolicy(pref.getGuestPolicy())
                .cleanlinessPreference(pref.getCleanlinessPreference())
                .sleepSchedule(pref.getSleepSchedule())
                .houseRules(pref.getHouseRules())
                .build();

        return PropertyDetailsResponseDTO.builder()
                .listingId(listing.getId())
                .listingTitle(rev.getListingTitle())
                .description(rev.getDescription())
                .listingType(rev.getListingType())
                .propertyType(rev.getPropertyType())
                .bhkConfiguration(rev.getBhkConfiguration())
                .bedrooms(rev.getBedrooms())
                .bathrooms(rev.getBathrooms())
                .balconies(rev.getBalconies())
                .builtUpArea(rev.getBuiltUpArea())
                .floorNumber(rev.getFloorNumber())
                .totalFloors(rev.getTotalFloors())
                .vacancies(rev.getVacancies())
                .existingOccupants(rev.getExistingOccupants())
                .furnishingStatus(rev.getFurnishingStatus())
                .availableImmediately(rev.isAvailableImmediately())
                .availableFrom(rev.getAvailableFrom())
                .locality(loc == null ? null : loc.getLocality())
                .city(loc == null ? null : loc.getCity())
                .state(loc == null ? null : loc.getState())
                .country(loc == null ? "India" : loc.getCountry())
                .pricing(pricingDTO)
                .amenities(amenities)
                .preferences(prefDTO)
                .images(mapImages(listing, revImages))
                .listedBy(toPublicOwner(listing.getOwner(), ownerProfile))
                .saved(saved)
                .ownedByCurrentUser(ownedByCurrentUser)
                .messagingAvailable(false) // Real-time messaging arrives in a later module
                .publishedAt(listing.getPublishedAt())
                .build();
    }

    private List<PropertyImageResponseDTO> mapImages(FlatListing listing, List<ListingRevisionImage> revImages) {
        if (revImages == null) return List.of();
        return revImages.stream()
                .sorted(Comparator.comparing(ListingRevisionImage::isCover).reversed()
                        .thenComparing(ListingRevisionImage::getDisplayOrder))
                .map(ri -> PropertyImageResponseDTO.builder()
                        .id(ri.getImage().getId())
                        .url(listingMapper.buildImageUrl(listing.getId(), ri.getImage().getId()))
                        .width(ri.getImage().getWidth())
                        .height(ri.getImage().getHeight())
                        .displayOrder(ri.getDisplayOrder())
                        .cover(ri.isCover())
                        .build())
                .toList();
    }

    private PropertyOwnerResponseDTO toPublicOwner(User owner, UserProfile profile) {
        String fullName = owner.getFullName() == null ? "FlatSync Member" : owner.getFullName().trim();
        String first = fullName.contains(" ") ? fullName.substring(0, fullName.indexOf(' ')) : fullName;
        String initials = buildInitials(fullName);
        String occupation = (profile != null && profile.getOccupation() != null)
                ? profile.getOccupation().name()
                : null;

        return PropertyOwnerResponseDTO.builder()
                .displayName(first)
                .initials(initials)
                .emailVerified(owner.isEmailVerified())
                .memberSince(owner.getCreatedAt())
                .occupation(occupation)
                .build();
    }

    private String buildInitials(String fullName) {
        String[] parts = fullName.trim().split("\\s+");
        if (parts.length == 0 || parts[0].isEmpty()) return "FS";
        if (parts.length == 1) return parts[0].substring(0, 1).toUpperCase();
        return (parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1)).toUpperCase();
    }
}
