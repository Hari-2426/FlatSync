package com.flatsync.listing.requestdtos;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateListingLocationRequestDTO {

    private Long version;

    @Size(max = 100, message = "Country must be 100 characters or fewer.")
    private String country;

    @Size(max = 100, message = "State must be 100 characters or fewer.")
    private String state;

    @Size(max = 100, message = "City must be 100 characters or fewer.")
    private String city;

    @Size(max = 120, message = "Locality must be 120 characters or fewer.")
    private String locality;

    @Size(max = 150, message = "Society name must be 150 characters or fewer.")
    private String societyName;

    @Size(max = 150, message = "Address line 1 must be 150 characters or fewer.")
    private String addressLine1;

    @Size(max = 150, message = "Address line 2 must be 150 characters or fewer.")
    private String addressLine2;

    @Size(max = 10, message = "PIN code must be 10 characters or fewer.")
    private String pinCode;

    @Size(max = 150, message = "Landmark must be 150 characters or fewer.")
    private String landmark;

    private BigDecimal latitude;
    private BigDecimal longitude;
}
