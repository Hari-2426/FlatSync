package com.flatsync.listing.responsedtos;

import com.flatsync.listing.enums.ChargeType;
import com.flatsync.listing.enums.PricingBasis;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ListingPricingResponseDTO {
    private PricingBasis pricingBasis;
    private BigDecimal monthlyRent;
    private BigDecimal securityDeposit;
    private BigDecimal maintenanceCharges;
    private BigDecimal brokerageCharges;
    private ChargeType electricityChargeType;
    private BigDecimal electricityAmount;
    private ChargeType waterChargeType;
    private BigDecimal waterAmount;
    private BigDecimal otherCharges;
    private boolean negotiable;
    private Integer minimumStayMonths;
    private Integer noticePeriodDays;

    // Authoritative server-calculated totals
    private BigDecimal estimatedMonthlyCost;
    private BigDecimal estimatedMoveInCost;
    private boolean hasUsageBasedCharges;
}
