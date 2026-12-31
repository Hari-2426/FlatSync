package com.flatsync.integration.email.responsedtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmailResponseDTO {

    private boolean sent;
    private String recipient;
    private Instant sentAt;
}
