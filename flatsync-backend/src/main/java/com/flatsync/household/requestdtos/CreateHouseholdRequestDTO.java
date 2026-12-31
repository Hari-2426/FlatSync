package com.flatsync.household.requestdtos;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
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
public class CreateHouseholdRequestDTO {

    @NotBlank(message = "Flat name is required.")
    @Size(max = 120, message = "Flat name must be 120 characters or fewer.")
    private String name;

    @NotBlank(message = "City is required.")
    @Size(max = 100)
    private String city;

    @NotBlank(message = "Locality is required.")
    @Size(max = 120)
    private String locality;

    @NotBlank(message = "BHK configuration is required.")
    @Size(max = 20)
    private String bhkConfiguration;

    @NotNull(message = "Maximum members is required.")
    @Min(value = 1, message = "Maximum members must be at least 1.")
    @Max(value = 20, message = "Maximum members cannot exceed 20.")
    private Integer maximumMembers;

    @Size(max = 30)
    private String propertyType;

    @Size(max = 30)
    private String furnishingStatus;

    @Size(max = 600)
    private String description;

    private UUID linkedListingId;
    private Boolean allowListingApplications;
}
