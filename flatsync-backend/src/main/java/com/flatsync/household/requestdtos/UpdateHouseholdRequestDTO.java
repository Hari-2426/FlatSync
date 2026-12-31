package com.flatsync.household.requestdtos;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateHouseholdRequestDTO {

    @Size(max = 120)
    private String name;

    @Size(max = 100)
    private String city;

    @Size(max = 120)
    private String locality;

    @Size(max = 20)
    private String bhkConfiguration;

    @Min(value = 1)
    @Max(value = 20)
    private Integer maximumMembers;

    @Size(max = 30)
    private String propertyType;

    @Size(max = 30)
    private String furnishingStatus;

    @Size(max = 600)
    private String description;

    private UUID linkedListingId;
    private Boolean clearLinkedListing;
    private Boolean allowListingApplications;
}
