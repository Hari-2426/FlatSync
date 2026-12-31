package com.flatsync.profile.requestdtos;

import com.flatsync.profile.enums.UserPurposeType;
import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.Set;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdatePurposeRequestDTO {

    @NotEmpty(message = "Please select at least one purpose.")
    private Set<UserPurposeType> purposes;
}
