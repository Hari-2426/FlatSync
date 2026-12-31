package com.flatsync.discovery.responsedtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PropertyImageResponseDTO {
    private UUID id;
    private String url;
    private Integer width;
    private Integer height;
    private int displayOrder;
    private boolean cover;
}
