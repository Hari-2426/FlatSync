package com.flatsync.listing.requestdtos;

import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReorderListingImagesRequestDTO {

    @NotEmpty(message = "Image IDs list cannot be empty.")
    private List<UUID> orderedImageIds;
}
