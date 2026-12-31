package com.flatsync.household.requestdtos;

import com.flatsync.household.enums.HouseholdRuleType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateHouseholdRuleRequestDTO {

    @Valid
    @NotNull(message = "Rules list is required.")
    private List<RuleEntry> rules;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RuleEntry {
        @NotNull
        private HouseholdRuleType ruleType;

        @NotBlank
        @Size(max = 100)
        private String ruleValue;

        @Size(max = 400)
        private String description;
    }
}
