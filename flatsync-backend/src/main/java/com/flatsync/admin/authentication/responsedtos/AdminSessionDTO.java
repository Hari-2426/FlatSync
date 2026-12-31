package com.flatsync.admin.authentication.responsedtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminSessionDTO {
    private UUID id;
    private Instant createdAt;
    private Instant lastSeenAt;
    private Instant expiresAt;
    private boolean current;
}
