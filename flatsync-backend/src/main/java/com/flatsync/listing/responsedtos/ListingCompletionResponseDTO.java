package com.flatsync.listing.responsedtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ListingCompletionResponseDTO {
    private int percentage;
    private boolean readyToPublish;
    private Map<String, Boolean> stepCompletion;
    private Map<String, List<String>> stepErrors;
    private List<ChecklistItemDTO> checklist;

    @Getter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ChecklistItemDTO {
        private String step;
        private String label;
        private boolean complete;
        private boolean required;
        private String message;
    }
}
