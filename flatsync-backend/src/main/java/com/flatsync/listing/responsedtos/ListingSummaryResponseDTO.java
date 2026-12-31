package com.flatsync.listing.responsedtos;

import com.flatsync.listing.enums.BhkConfiguration;
import com.flatsync.listing.enums.ListingStatus;
import com.flatsync.listing.enums.ListingStep;
import com.flatsync.listing.enums.ListingType;
import com.flatsync.listing.enums.PricingBasis;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ListingSummaryResponseDTO {
    private UUID listingId;
    private ListingStatus status;
    private boolean hasPendingDraftEdits;
    private String listingTitle;
    private ListingType listingType;
    private BhkConfiguration bhkConfiguration;
    private String city;
    private String locality;
    private BigDecimal monthlyRent;
    private PricingBasis pricingBasis;
    private boolean availableImmediately;
    private LocalDate availableFrom;
    private String coverImageUrl;
    private ListingStep lastVisitedStep;
    private int completionPercentage;
    private Instant publishedAt;
    private Instant expiresAt;
    private Instant updatedAt;
}
