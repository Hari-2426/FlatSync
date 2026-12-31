package com.flatsync.location.responsedtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RecentLocationResponseDTO {
    private UUID id;
    private String city;
    private String state;
    private String locality;
    private Instant selectedAt;
}
