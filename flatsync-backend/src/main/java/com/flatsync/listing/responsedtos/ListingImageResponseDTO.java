package com.flatsync.listing.responsedtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ListingImageResponseDTO {
    private UUID id;
    private String url;
    private String contentType;
    private Long fileSize;
    private Integer width;
    private Integer height;
    private Integer displayOrder;
    private boolean cover;
}
