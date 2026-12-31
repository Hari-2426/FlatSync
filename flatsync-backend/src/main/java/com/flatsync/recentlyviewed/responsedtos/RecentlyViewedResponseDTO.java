package com.flatsync.recentlyviewed.responsedtos;

import com.flatsync.listing.enums.BhkConfiguration;
import com.flatsync.listing.enums.ListingType;
import com.flatsync.listing.enums.PricingBasis;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RecentlyViewedResponseDTO {
    private UUID listingId;
    private String listingTitle;
    private String city;
    private String locality;
    private ListingType listingType;
    private BhkConfiguration bhkConfiguration;
    private BigDecimal monthlyRent;
    private PricingBasis pricingBasis;
    private String coverImageUrl;
    private boolean saved;
    private Instant firstViewedAt;
    private Instant lastViewedAt;
}
