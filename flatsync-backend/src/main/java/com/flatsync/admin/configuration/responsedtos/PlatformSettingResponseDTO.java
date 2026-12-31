package com.flatsync.admin.configuration.responsedtos;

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
public class PlatformSettingResponseDTO {
    private UUID id;
    private String key;
    private String value;
    private String valueType;
    private String description;
    private UUID updatedBy;
    private Instant updatedAt;
    private long version;
}
