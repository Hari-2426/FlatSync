package com.flatsync.groupcompatibility.responsedtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CompatibilityFactorResponseDTO {

    private String factor;
    private String label;
    private String summary;
    private String status; // MATCH | PARTIAL | DIFFERS | UNKNOWN
    private String classification; // COMPATIBLE | PARTIALLY_COMPATIBLE | DIFFERENT | UNAVAILABLE
    private String classificationLabel; // Compatible | Partially compatible | Different | Not enough information
    private Integer weightPercent; // Factor weight (e.g. 20, 15, 10)
    private Integer scorePercent; // Aggregate 0-100 rounded for compact visual indicator only (null when unavailable/redacted)
}
