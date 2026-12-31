package com.flatsync.listing.responsedtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ListingLocationResponseDTO {
    private String country;
    private String state;
    private String city;
    private String locality;
    private String societyName;
    private String addressLine1;
    private String addressLine2;
    private String pinCode;
    private String landmark;
    private BigDecimal latitude;
    private BigDecimal longitude;
}
