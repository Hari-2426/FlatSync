package com.flatsync.connection.responsedtos;

import com.flatsync.connection.enums.ConnectionStatus;
import com.flatsync.flatmate.enums.FlatmateIntent;
import com.flatsync.profile.enums.Occupation;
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
public class ConnectionRequestResponseDTO {
    private UUID requestId;
    private UUID profileId;
    private String displayName;
    private String avatarUrl;
    private boolean emailVerified;
    private Occupation occupation;
    private FlatmateIntent intent;
    private String city;
    private String primaryLocality;
    private Integer compatibilityScore;
    private int comparedFactors;
    private ConnectionStatus status;
    private boolean incoming;
    private boolean profileVisible;
    private Instant createdAt;
    private Instant respondedAt;
}
