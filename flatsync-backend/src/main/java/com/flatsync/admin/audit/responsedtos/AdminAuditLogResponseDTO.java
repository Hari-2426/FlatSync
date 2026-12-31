package com.flatsync.admin.audit.responsedtos;

import com.flatsync.admin.audit.enums.AuditOutcome;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminAuditLogResponseDTO {
    private UUID id;
    private UUID administratorId;
    private String administratorName;
    private String administratorEmail;
    private String actionType;
    private String targetType;
    private UUID targetId;
    private Map<String, Object> beforeSnapshot;
    private Map<String, Object> afterSnapshot;
    private String reason;
    private AuditOutcome outcome;
    private String correlationId;
    private Instant createdAt;
}
