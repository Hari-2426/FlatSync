package com.flatsync.admin.propertymanagement.responsedtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminPropertyDTO {
    private UUID id;
    private String title;
    private String description;
    private String ownerName;
    private UUID ownerId;
    private String city;
    private String locality;
    private String listingType;
    private String propertyType;
    private String bhkConfiguration;
    private String furnishingStatus;
    private BigDecimal monthlyRent;
    private BigDecimal securityDeposit;
    private String status;
    private String moderationStatus;
    private String moderationReason;
    private Instant moderatedAt;
    private Instant publishedAt;
    private String coverImageUrl;
    private List<String> imageUrls;
    private List<String> amenities;
    private long reportCount;
}
