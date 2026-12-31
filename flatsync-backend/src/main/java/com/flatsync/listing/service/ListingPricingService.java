package com.flatsync.listing.service;

import com.flatsync.listing.entity.ListingPricing;
import com.flatsync.listing.responsedtos.ListingPricingResponseDTO;

public interface ListingPricingService {
    ListingPricingResponseDTO toResponseWithTotals(ListingPricing pricing);
}
