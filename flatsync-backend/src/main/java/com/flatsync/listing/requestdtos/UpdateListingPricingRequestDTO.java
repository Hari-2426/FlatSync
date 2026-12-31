package com.flatsync.listing.requestdtos;

import com.flatsync.listing.enums.ChargeType;
import com.flatsync.listing.enums.PricingBasis;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateListingPricingRequestDTO {

    private Long version;

    private PricingBasis pricingBasis;

    @DecimalMin(value = "0.00", message = "Monthly rent cannot be negative.")
    private BigDecimal monthlyRent;

    @DecimalMin(value = "0.00", message = "Security deposit cannot be negative.")
    private BigDecimal securityDeposit;

    @DecimalMin(value = "0.00", message = "Maintenance charges cannot be negative.")
    private BigDecimal maintenanceCharges;

    @DecimalMin(value = "0.00", message = "Brokerage charges cannot be negative.")
    private BigDecimal brokerageCharges;

    private ChargeType electricityChargeType;

    @DecimalMin(value = "0.00", message = "Electricity amount cannot be negative.")
    private BigDecimal electricityAmount;

    private ChargeType waterChargeType;

    @DecimalMin(value = "0.00", message = "Water amount cannot be negative.")
    private BigDecimal waterAmount;

    @DecimalMin(value = "0.00", message = "Other charges cannot be negative.")
    private BigDecimal otherCharges;

    private Boolean negotiable;

    @Min(value = 0, message = "Minimum stay months cannot be negative.")
    private Integer minimumStayMonths;

    @Min(value = 0, message = "Notice period days cannot be negative.")
    private Integer noticePeriodDays;
}
