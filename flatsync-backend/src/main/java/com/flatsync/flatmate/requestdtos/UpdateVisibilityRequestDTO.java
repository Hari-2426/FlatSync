package com.flatsync.flatmate.requestdtos;

import com.flatsync.flatmate.enums.DiscoveryVisibility;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateVisibilityRequestDTO {

    @NotNull(message = "Visibility status is required.")
    private DiscoveryVisibility visibility;
}
