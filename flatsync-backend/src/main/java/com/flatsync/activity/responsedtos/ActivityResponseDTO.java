package com.flatsync.activity.responsedtos;

import com.flatsync.activity.enums.ActivityType;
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
public class ActivityResponseDTO {
    private UUID id;
    private ActivityType activityType;
    private String message;
    private UUID referenceId;
    private String referenceType;
    private String resourceTitle;
    private boolean resourceAccessible;
    private String targetPath;
    private Instant createdAt;
}
