package com.flatsync.location.responsedtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LocationResponseDTO {
    private UUID id;
    private String city;
    private String state;
    private boolean unionTerritory;
    private boolean popular;
}
