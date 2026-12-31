package com.flatsync.discovery;

import com.flatsync.discovery.constants.DiscoveryConstants;
import com.flatsync.discovery.mapper.PropertyDiscoveryMapper;
import com.flatsync.discovery.requestdtos.PropertyFilterRequestDTO;
import com.flatsync.discovery.responsedtos.PropertyDetailsResponseDTO;
import com.flatsync.discovery.validator.PropertySearchValidator;
import com.flatsync.exception.BadRequestException;
import com.flatsync.listing.entity.FlatListing;
import com.flatsync.listing.entity.FlatListingRevision;
import com.flatsync.listing.entity.ListingLocation;
import com.flatsync.listing.entity.ListingPricing;
import com.flatsync.listing.enums.ChargeType;
import com.flatsync.listing.enums.ListingStatus;
import com.flatsync.listing.enums.ListingType;
import com.flatsync.listing.enums.PricingBasis;
import com.flatsync.listing.mapper.ListingMapper;
import com.flatsync.listing.serviceimpl.ListingPricingServiceImpl;
import com.flatsync.listing.validator.ListingPricingValidator;
import com.flatsync.profile.entity.UserProfile;
import com.flatsync.profile.enums.Occupation;
import com.flatsync.user.entity.User;
import com.flatsync.user.enums.AccountStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DiscoveryAndSavedListingTest {

    private final PropertySearchValidator validator = new PropertySearchValidator();
    private final ListingPricingServiceImpl pricingService = new ListingPricingServiceImpl(new ListingPricingValidator());
    private final PropertyDiscoveryMapper mapper = new PropertyDiscoveryMapper(pricingService, new ListingMapper(pricingService));

    @Test
    void normalizeCity_mapsCommonIndianAliasesAndTrims() {
        assertThat(DiscoveryConstants.normalizeCity("  Bangalore  ")).isEqualTo("Bengaluru");
        assertThat(DiscoveryConstants.normalizeCity("gurgaon")).isEqualTo("Gurugram");
        assertThat(DiscoveryConstants.normalizeCity("BOMBAY")).isEqualTo("Mumbai");
        assertThat(DiscoveryConstants.normalizeCity("Hyderabad")).isEqualTo("Hyderabad");
        assertThat(DiscoveryConstants.normalizeCity("   ")).isNull();
    }

    @Test
    void validator_clampsPageSizeAndRejectsInvalidBudgets() {
        PropertyFilterRequestDTO filter = PropertyFilterRequestDTO.builder()
                .city("Bangalore")
                .page(-3)
                .size(500)
                .amenities(List.of(" wifi ", "WIFI", "ac"))
                .minimumRent(new BigDecimal("10000"))
                .maximumRent(new BigDecimal("25000"))
                .build();

        validator.validateAndNormalize(filter);
        assertThat(filter.getCity()).isEqualTo("Bengaluru");
        assertThat(filter.getPage()).isEqualTo(0);
        assertThat(filter.getSize()).isEqualTo(DiscoveryConstants.MAX_PAGE_SIZE);
        assertThat(filter.getAmenities()).containsExactly("WIFI", "AC");

        PropertyFilterRequestDTO badRange = PropertyFilterRequestDTO.builder()
                .minimumRent(new BigDecimal("30000"))
                .maximumRent(new BigDecimal("10000"))
                .build();
        assertThatThrownBy(() -> validator.validateAndNormalize(badRange))
                .isInstanceOf(BadRequestException.class);

        PropertyFilterRequestDTO negDeposit = PropertyFilterRequestDTO.builder()
                .maximumDeposit(new BigDecimal("-500"))
                .build();
        assertThatThrownBy(() -> validator.validateAndNormalize(negDeposit))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void mapper_excludesPrivateAddressAndPrivateOwnerFields() {
        User owner = User.builder()
                .fullName("Riya Nair")
                .email("secret@example.com")
                .passwordHash("hashed")
                .accountStatus(AccountStatus.ACTIVE)
                .emailVerified(true)
                .build();
        owner.setId(UUID.randomUUID());
        owner.setCreatedAt(Instant.parse("2026-01-15T00:00:00Z"));

        UserProfile profile = UserProfile.builder()
                .user(owner)
                .occupation(Occupation.WORKING_PROFESSIONAL)
                .mobileNumber("+919876543210")
                .addressLine1("Secret Home 123")
                .profileImageKey("avatars/secret.jpg")
                .build();

        FlatListing listing = FlatListing.builder()
                .owner(owner)
                .status(ListingStatus.ACTIVE)
                .publishedRevisionId(UUID.randomUUID())
                .publishedAt(Instant.now())
                .build();
        listing.setId(UUID.randomUUID());

        FlatListingRevision rev = FlatListingRevision.builder()
                .listing(listing)
                .listingTitle("2 BHK Flat in Gachibowli")
                .listingType(ListingType.ENTIRE_FLAT)
                .location(ListingLocation.builder()
                        .country("India")
                        .state("Telangana")
                        .city("Hyderabad")
                        .locality("Gachibowli")
                        .societyName("Secret Tower")
                        .addressLine1("Flat 909 Secret Road")
                        .pinCode("500032")
                        .build())
                .pricing(ListingPricing.builder()
                        .pricingBasis(PricingBasis.WHOLE_PROPERTY)
                        .monthlyRent(new BigDecimal("20000.00"))
                        .maintenanceCharges(new BigDecimal("2000.00"))
                        .securityDeposit(new BigDecimal("40000.00"))
                        .electricityChargeType(ChargeType.AS_PER_USAGE)
                        .waterChargeType(ChargeType.INCLUDED)
                        .build())
                .build();

        PropertyDetailsResponseDTO details = mapper.toDetailsDTO(listing, rev, List.of(), profile, true, false);
        assertThat(details.getLocality()).isEqualTo("Gachibowli");
        assertThat(details.getCity()).isEqualTo("Hyderabad");
        assertThat(details.getPricing().getEstimatedMonthlyCost()).isEqualByComparingTo("22000.00");
        assertThat(details.getPricing().getEstimatedMoveInCost()).isEqualByComparingTo("62000.00");
        assertThat(details.getPricing().isHasUsageBasedCharges()).isTrue();
        assertThat(details.getListedBy().getDisplayName()).isEqualTo("Riya");
        assertThat(details.getListedBy().getInitials()).isEqualTo("RN");
        assertThat(details.getListedBy().isEmailVerified()).isTrue();
        assertThat(details.getListedBy().getOccupation()).isEqualTo("WORKING_PROFESSIONAL");
        assertThat(details.isMessagingAvailable()).isFalse();
        assertThat(details.isSaved()).isTrue();
    }
}
