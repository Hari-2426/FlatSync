package com.flatsync.admin.moderation.requestdtos;

import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.UUID;

@Data
public class ReportActionRequestDTO {
    @Size(max = 1000)
    private String resolution;

    @Size(max = 2000)
    private String internalNote;

    private UUID assignToAdminId;
}
