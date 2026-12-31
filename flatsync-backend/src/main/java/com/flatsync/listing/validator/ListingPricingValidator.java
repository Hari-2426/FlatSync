package com.flatsync.listing.validator;

import com.flatsync.exception.BadRequestException;
import com.flatsync.listing.constants.ListingConstants;
import com.flatsync.listing.enums.ChargeType;
import com.flatsync.listing.enums.ListingType;
import com.flatsync.listing.enums.PricingBasis;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class ListingPricingValidator {

    private static final BigDecimal MAX_MONEY = new BigDecimal(ListingConstants.MAX_MONEY_VALUE);

    public void validateBasisCompatibility(ListingType listingType, PricingBasis basis) {
        if (listingType == null || basis == null) {
            return;
        }
        boolean allowed = switch (listingType) {
            case ENTIRE_FLAT -> basis == PricingBasis.WHOLE_PROPERTY;
            case PRIVATE_ROOM -> basis == PricingBasis.PER_ROOM || basis == PricingBasis.PER_PERSON;
            case SHARED_ROOM -> basis == PricingBasis.PER_PERSON;
        };
        if (!allowed) {
            throw new BadRequestException(
                    "INVALID_PRICING_BASIS",
                    "Selected pricing basis is not compatible with " + listingType.name().replace('_', ' ').toLowerCase() + "."
            );
        }
    }

    public void validateAmount(BigDecimal value, String fieldLabel) {
        if (value == null) return;
        if (value.compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException("INVALID_AMOUNT", fieldLabel + " cannot be negative.");
        }
        if (value.compareTo(MAX_MONEY) > 0) {
            throw new BadRequestException("INVALID_AMOUNT", fieldLabel + " exceeds the maximum supported amount.");
        }
    }

    public BigDecimal resolveApplicableCharge(ChargeType type, BigDecimal amount) {
        if (type == ChargeType.FIXED && amount != null && amount.compareTo(BigDecimal.ZERO) > 0) {
            return amount;
        }
        return BigDecimal.ZERO;
    }
}
