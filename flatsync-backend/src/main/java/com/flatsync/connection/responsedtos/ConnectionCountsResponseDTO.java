package com.flatsync.connection.responsedtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConnectionCountsResponseDTO {
    private long receivedPending;
    private long sentPending;
}
