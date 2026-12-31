package com.flatsync.listing;

import com.flatsync.exception.BadRequestException;
import com.flatsync.listing.entity.FlatListingRevision;
import com.flatsync.listing.entity.ListingImage;
import com.flatsync.listing.entity.ListingLocation;
import com.flatsync.listing.entity.ListingPricing;
import com.flatsync.listing.entity.ListingRevisionImage;
import com.flatsync.listing.enums.ChargeType;
import com.flatsync.listing.enums.ListingStatus;
import com.flatsync.listing.enums.ListingType;
import com.flatsync.listing.enums.PricingBasis;
import com.flatsync.listing.enums.PropertyType;
import com.flatsync.listing.exception.InvalidListingStatusException;
import com.flatsync.listing.responsedtos.ListingCompletionResponseDTO;
import com.flatsync.listing.responsedtos.ListingPricingResponseDTO;
import com.flatsync.listing.serviceimpl.ListingPricingServiceImpl;
import com.flatsync.listing.validator.ListingPricingValidator;
import com.flatsync.listing.validator.ListingPublicationValidator;
import com.flatsync.listing.validator.ListingStatusValidator;
import com.flatsync.preference.enums.FurnishingPreference;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ListingModuleTest {

    private final ListingPricingValidator pricingValidator = new ListingPricingValidator();
    private final ListingPricingServiceImpl pricingService = new ListingPricingServiceImpl(pricingValidator);
    private final ListingPublicationValidator publicationValidator = new ListingPublicationValidator();
    private final ListingStatusValidator statusValidator = new ListingStatusValidator();

    @Test
    void pricingCalculation_exactBigDecimalWithFixedAndUsageCharges() {
        ListingPricing pricing = ListingPricing.builder()
                .pricingBasis(PricingBasis.WHOLE_PROPERTY)
                .monthlyRent(new BigDecimal("15000.00"))
                .maintenanceCharges(new BigDecimal("1000.00"))
                .electricityChargeType(ChargeType.FIXED)
                .electricityAmount(new BigDecimal("500.00"))
                .waterChargeType(ChargeType.AS_PER_USAGE)
                .waterAmount(new BigDecimal("999.00")) // must NOT be counted when AS_PER_USAGE
                .securityDeposit(new BigDecimal("30000.00"))
                .brokerageCharges(new BigDecimal("5000.00"))
                .otherCharges(new BigDecimal("250.50"))
                .build();

        ListingPricingResponseDTO res = pricingService.toResponseWithTotals(pricing);
        assertThat(res.getEstimatedMonthlyCost()).isEqualByComparingTo("16500.00");
        assertThat(res.getEstimatedMoveInCost()).isEqualByComparingTo("51750.50");
        assertThat(res.isHasUsageBasedCharges()).isTrue();
    }

    @Test
    void pricingValidator_checksBasisCompatibilityAndRejectsNegative() {
        pricingValidator.validateBasisCompatibility(ListingType.ENTIRE_FLAT, PricingBasis.WHOLE_PROPERTY);
        pricingValidator.validateBasisCompatibility(ListingType.PRIVATE_ROOM, PricingBasis.PER_ROOM);
        pricingValidator.validateBasisCompatibility(ListingType.PRIVATE_ROOM, PricingBasis.PER_PERSON);
        pricingValidator.validateBasisCompatibility(ListingType.SHARED_ROOM, PricingBasis.PER_PERSON);

        assertThatThrownBy(() ->
                pricingValidator.validateBasisCompatibility(ListingType.ENTIRE_FLAT, PricingBasis.PER_PERSON))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() ->
                pricingValidator.validateBasisCompatibility(ListingType.SHARED_ROOM, PricingBasis.WHOLE_PROPERTY))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() ->
                pricingValidator.validateAmount(new BigDecimal("-1"), "Monthly rent"))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void publicationValidator_rejectsIncompleteAndAcceptsSimplifiedListingWithoutOptionalFields() {
        FlatListingRevision incomplete = FlatListingRevision.builder()
                .listingTitle("Short")
                .build();
        ListingCompletionResponseDTO comp1 = publicationValidator.evaluate(incomplete, List.of());
        assertThat(comp1.isReadyToPublish()).isFalse();
        assertThat(comp1.getStepErrors().get("SPACE")).isNotEmpty();
        assertThat(comp1.getStepErrors().get("LOCATION_RENT")).isNotEmpty();
        assertThat(comp1.getStepErrors().get("PHOTOS")).isNotEmpty();

        // Property type, bathrooms, state, description, amenities & preferences are now optional
        FlatListingRevision minimal = FlatListingRevision.builder()
                .listingType(ListingType.ENTIRE_FLAT)
                .furnishingStatus(FurnishingPreference.FULLY_FURNISHED)
                .availableImmediately(true)
                .location(ListingLocation.builder()
                        .country("India").city("Hyderabad").locality("Gachibowli").build())
                .pricing(ListingPricing.builder()
                        .pricingBasis(PricingBasis.WHOLE_PROPERTY)
                        .monthlyRent(new BigDecimal("22000.00"))
                        .electricityChargeType(ChargeType.INCLUDED)
                        .waterChargeType(ChargeType.INCLUDED)
                        .build())
                .build();

        List<ListingRevisionImage> photos = List.of(
                ListingRevisionImage.builder().imageId(UUID.randomUUID()).image(new ListingImage()).displayOrder(0).cover(true).build(),
                ListingRevisionImage.builder().imageId(UUID.randomUUID()).image(new ListingImage()).displayOrder(1).cover(false).build(),
                ListingRevisionImage.builder().imageId(UUID.randomUUID()).image(new ListingImage()).displayOrder(2).cover(false).build()
        );

        ListingCompletionResponseDTO comp2 = publicationValidator.evaluate(minimal, photos);
        assertThat(comp2.isReadyToPublish()).isTrue();
        assertThat(comp2.getStepCompletion().get("SPACE")).isTrue();
        assertThat(comp2.getStepCompletion().get("LOCATION_RENT")).isTrue();
        assertThat(comp2.getStepCompletion().get("PHOTOS")).isTrue();
        assertThat(comp2.getPercentage()).isGreaterThanOrEqualTo(90);

        // Private room requires at least 1 available room
        FlatListingRevision privateRoomMissingCount = FlatListingRevision.builder()
                .listingType(ListingType.PRIVATE_ROOM)
                .furnishingStatus(FurnishingPreference.SEMI_FURNISHED)
                .vacancies(0)
                .availableImmediately(true)
                .build();
        assertThat(publicationValidator.evaluate(privateRoomMissingCount, photos).getStepErrors().get("SPACE"))
                .anyMatch(msg -> msg.contains("room count"));

        // Auto title generation & legacy step mapping
        assertThat(publicationValidator.generateDefaultTitle(minimal)).isEqualTo("Apartment Flat in Gachibowli");
        assertThat(com.flatsync.listing.enums.ListingStep.PROPERTY.toCanonicalFiveStep())
                .isEqualTo(com.flatsync.listing.enums.ListingStep.SPACE);
        assertThat(com.flatsync.listing.enums.ListingStep.PRICING.toCanonicalFiveStep())
                .isEqualTo(com.flatsync.listing.enums.ListingStep.LOCATION_RENT);
        assertThat(com.flatsync.listing.enums.ListingStep.PREFERENCES.toCanonicalFiveStep())
                .isEqualTo(com.flatsync.listing.enums.ListingStep.FEATURES);
        assertThat(com.flatsync.listing.enums.ListingStep.PREVIEW.toCanonicalFiveStep())
                .isEqualTo(com.flatsync.listing.enums.ListingStep.REVIEW);
    }

    @Test
    void statusValidator_enforcesAllowedLifecycleTransitions() {
        statusValidator.validateTransition(ListingStatus.DRAFT, ListingStatus.ACTIVE);
        statusValidator.validateTransition(ListingStatus.ACTIVE, ListingStatus.PAUSED);
        statusValidator.validateTransition(ListingStatus.PAUSED, ListingStatus.ACTIVE);
        statusValidator.validateTransition(ListingStatus.ACTIVE, ListingStatus.OCCUPIED);
        statusValidator.validateTransition(ListingStatus.OCCUPIED, ListingStatus.ACTIVE);
        statusValidator.validateTransition(ListingStatus.EXPIRED, ListingStatus.ACTIVE);
        statusValidator.validateTransition(ListingStatus.DRAFT, ListingStatus.REMOVED);

        assertThatThrownBy(() -> statusValidator.validateTransition(ListingStatus.DRAFT, ListingStatus.PAUSED))
                .isInstanceOf(InvalidListingStatusException.class);
        assertThatThrownBy(() -> statusValidator.validateTransition(ListingStatus.REMOVED, ListingStatus.ACTIVE))
                .isInstanceOf(InvalidListingStatusException.class);
    }
}
