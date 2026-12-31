package com.flatsync.listing.entity;

import com.flatsync.listing.enums.ChargeType;
import com.flatsync.listing.enums.PricingBasis;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "flat_listing_pricing")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ListingPricing {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "revision_id", nullable = false, unique = true)
    private FlatListingRevision revision;

    @Enumerated(EnumType.STRING)
    @Column(name = "pricing_basis", length = 20)
    private PricingBasis pricingBasis;

    @Column(name = "monthly_rent", precision = 12, scale = 2)
    private BigDecimal monthlyRent;

    @Column(name = "security_deposit", precision = 12, scale = 2)
    private BigDecimal securityDeposit;

    @Column(name = "maintenance_charges", precision = 12, scale = 2)
    private BigDecimal maintenanceCharges;

    @Column(name = "brokerage_charges", precision = 12, scale = 2)
    private BigDecimal brokerageCharges;

    @Enumerated(EnumType.STRING)
    @Column(name = "electricity_charge_type", nullable = false, length = 20)
    @Builder.Default
    private ChargeType electricityChargeType = ChargeType.INCLUDED;

    @Column(name = "electricity_amount", precision = 12, scale = 2)
    private BigDecimal electricityAmount;

    @Enumerated(EnumType.STRING)
    @Column(name = "water_charge_type", nullable = false, length = 20)
    @Builder.Default
    private ChargeType waterChargeType = ChargeType.INCLUDED;

    @Column(name = "water_amount", precision = 12, scale = 2)
    private BigDecimal waterAmount;

    @Column(name = "other_charges", precision = 12, scale = 2)
    private BigDecimal otherCharges;

    @Column(name = "negotiable", nullable = false)
    @Builder.Default
    private boolean negotiable = false;

    @Column(name = "minimum_stay_months")
    private Integer minimumStayMonths;

    @Column(name = "notice_period_days")
    private Integer noticePeriodDays;
}
