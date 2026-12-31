package com.flatsync.savedflatmate.responsedtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SavedFlatmateActionResponseDTO {
    private UUID profileId;
    private boolean saved;
    private long totalSaved;
}
