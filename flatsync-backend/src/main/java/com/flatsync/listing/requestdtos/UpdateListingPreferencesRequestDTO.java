package com.flatsync.listing.requestdtos;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateListingPreferencesRequestDTO {

    private Long version;

    private String occupationPreference;
    private String foodPreference;
    private String smokingPolicy;
    private String drinkingPolicy;
    private String petPolicy;
    private String guestPolicy;
    private String cleanlinessPreference;
    private String sleepSchedule;

    @Size(max = 1000, message = "House rules must be 1000 characters or fewer.")
    private String houseRules;
}
