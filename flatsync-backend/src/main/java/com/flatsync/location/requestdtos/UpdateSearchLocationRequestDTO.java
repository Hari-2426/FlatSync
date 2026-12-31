package com.flatsync.location.requestdtos;

import com.flatsync.location.enums.LocationMode;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateSearchLocationRequestDTO {

    @NotNull(message = "Location mode is required.")
    private LocationMode locationMode;

    @Size(max = 100)
    private String city;

    @Size(max = 100)
    private String state;

    @Size(max = 120)
    private String locality;

    @Size(max = 30)
    private String locationSource;
}
