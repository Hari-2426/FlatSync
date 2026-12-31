package com.flatsync.moderation.requestdtos;

import com.flatsync.moderation.enums.ReportReason;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateReportRequestDTO {

    @NotNull(message = "Reported profile ID is required.")
    private UUID reportedProfileId;

    @NotNull(message = "Please select a report reason.")
    private ReportReason reason;

    @Size(max = 500, message = "Description cannot exceed 500 characters.")
    private String description;
}
