package com.flatsync.location.responsedtos;

import com.flatsync.location.enums.LocationMode;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SearchLocationResponseDTO {
    private LocationMode locationMode;
    private String city;
    private String state;
    private String locality;
    private String locationSource;
    private Instant selectedAt;
}
