package com.flatsync.moderation.responsedtos;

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
public class BlockedUserResponseDTO {
    private UUID blockId;
    private UUID profileId;
    private String displayName;
    private Instant blockedAt;
}
