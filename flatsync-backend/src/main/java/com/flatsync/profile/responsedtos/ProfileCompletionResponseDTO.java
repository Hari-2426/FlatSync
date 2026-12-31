package com.flatsync.profile.responsedtos;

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
public class ProfileCompletionResponseDTO {

    private int percentage;
    private Map<String, Integer> sectionScores;
    private List<String> suggestions;
}
