package com.flatsync.savedlisting.responsedtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SavedListingActionResponseDTO {
    private UUID listingId;
    private boolean saved;
    private long totalSaved;
}
