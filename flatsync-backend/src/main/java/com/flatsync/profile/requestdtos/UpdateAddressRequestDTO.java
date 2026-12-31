package com.flatsync.profile.requestdtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateAddressRequestDTO {

    @Size(max = 150, message = "Address line 1 must be 150 characters or fewer.")
    private String addressLine1;

    @Size(max = 150, message = "Address line 2 must be 150 characters or fewer.")
    private String addressLine2;

    @NotBlank(message = "Current city is required.")
    @Size(min = 2, max = 100, message = "Current city must be between 2 and 100 characters.")
    private String currentCity;

    @Size(max = 100, message = "State must be 100 characters or fewer.")
    private String state;

    @Size(max = 10, message = "PIN code must be 10 characters or fewer.")
    private String pinCode;

    @Size(max = 100, message = "Country must be 100 characters or fewer.")
    private String country;
}
