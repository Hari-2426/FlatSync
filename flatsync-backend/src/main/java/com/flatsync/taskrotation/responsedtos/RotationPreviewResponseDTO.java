package com.flatsync.taskrotation.responsedtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RotationPreviewResponseDTO {
    private UUID scheduleId;
    private String frequencyLabel;
    private List<OccurrencePreview> occurrences;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class OccurrencePreview {
        private int sequenceIndex;
        private Instant occurrenceAt;
        private UUID assigneeUserId;
        private String assigneeName;
        private String assigneeAvatarUrl;
    }
}
