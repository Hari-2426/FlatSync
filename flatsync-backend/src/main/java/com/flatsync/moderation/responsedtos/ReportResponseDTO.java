package com.flatsync.moderation.responsedtos;

import com.flatsync.moderation.enums.ReportStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReportResponseDTO {
    private UUID reportId;
    private ReportStatus status;
    private Instant submittedAt;
}
