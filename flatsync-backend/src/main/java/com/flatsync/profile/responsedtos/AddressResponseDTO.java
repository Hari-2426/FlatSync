package com.flatsync.profile.responsedtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AddressResponseDTO {

    private String addressLine1;
    private String addressLine2;
    private String currentCity;
    private String state;
    private String pinCode;
    private String country;
}
