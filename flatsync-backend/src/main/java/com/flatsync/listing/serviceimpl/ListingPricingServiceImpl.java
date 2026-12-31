package com.flatsync.listing.serviceimpl;

import com.flatsync.listing.entity.ListingPricing;
import com.flatsync.listing.enums.ChargeType;
import com.flatsync.listing.responsedtos.ListingPricingResponseDTO;
import com.flatsync.listing.service.ListingPricingService;
import com.flatsync.listing.validator.ListingPricingValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
@RequiredArgsConstructor
public class ListingPricingServiceImpl implements ListingPricingService {

    private final ListingPricingValidator pricingValidator;

    @Override
    public ListingPricingResponseDTO toResponseWithTotals(ListingPricing pricing) {
        if (pricing == null) {
            return ListingPricingResponseDTO.builder()
                    .electricityChargeType(ChargeType.INCLUDED)
                    .waterChargeType(ChargeType.INCLUDED)
                    .estimatedMonthlyCost(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP))
                    .estimatedMoveInCost(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP))
                    .hasUsageBasedCharges(false)
                    .build();
        }

        BigDecimal rent = nonNull(pricing.getMonthlyRent());
        BigDecimal maintenance = nonNull(pricing.getMaintenanceCharges());
        BigDecimal elecFixed = pricingValidator.resolveApplicableCharge(
                pricing.getElectricityChargeType(), pricing.getElectricityAmount());
        BigDecimal waterFixed = pricingValidator.resolveApplicableCharge(
                pricing.getWaterChargeType(), pricing.getWaterAmount());
        BigDecimal deposit = nonNull(pricing.getSecurityDeposit());
        BigDecimal brokerage = nonNull(pricing.getBrokerageCharges());
        BigDecimal other = nonNull(pricing.getOtherCharges());

        BigDecimal monthlyCost = rent.add(maintenance).add(elecFixed).add(waterFixed)
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal moveInCost = monthlyCost.add(deposit).add(brokerage).add(other)
                .setScale(2, RoundingMode.HALF_UP);

        boolean hasUsage = pricing.getElectricityChargeType() == ChargeType.AS_PER_USAGE
                || pricing.getWaterChargeType() == ChargeType.AS_PER_USAGE;

        return ListingPricingResponseDTO.builder()
                .pricingBasis(pricing.getPricingBasis())
                .monthlyRent(pricing.getMonthlyRent())
                .securityDeposit(pricing.getSecurityDeposit())
                .maintenanceCharges(pricing.getMaintenanceCharges())
                .brokerageCharges(pricing.getBrokerageCharges())
                .electricityChargeType(pricing.getElectricityChargeType())
                .electricityAmount(pricing.getElectricityAmount())
                .waterChargeType(pricing.getWaterChargeType())
                .waterAmount(pricing.getWaterAmount())
                .otherCharges(pricing.getOtherCharges())
                .negotiable(pricing.isNegotiable())
                .minimumStayMonths(pricing.getMinimumStayMonths())
                .noticePeriodDays(pricing.getNoticePeriodDays())
                .estimatedMonthlyCost(monthlyCost)
                .estimatedMoveInCost(moveInCost)
                .hasUsageBasedCharges(hasUsage)
                .build();
    }

    private BigDecimal nonNull(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
