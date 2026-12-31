package com.flatsync.listing.responsedtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ListingPreferencesResponseDTO {
    private String occupationPreference;
    private String foodPreference;
    private String smokingPolicy;
    private String drinkingPolicy;
    private String petPolicy;
    private String guestPolicy;
    private String cleanlinessPreference;
    private String sleepSchedule;
    private String houseRules;
}
