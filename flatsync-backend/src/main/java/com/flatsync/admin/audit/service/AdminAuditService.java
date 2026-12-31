package com.flatsync.admin.audit.service;

import com.flatsync.admin.audit.enums.AuditOutcome;
import com.flatsync.admin.audit.responsedtos.AdminAuditLogResponseDTO;
import org.springframework.data.domain.Page;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface AdminAuditService {
    void record(
            UUID administratorId,
            String actionType,
            String targetType,
            UUID targetId,
            Map<String, Object> beforeSnapshot,
            Map<String, Object> afterSnapshot,
            String reason,
            AuditOutcome outcome
    );

    Page<AdminAuditLogResponseDTO> searchLogs(
            UUID adminId,
            String actionType,
            String targetType,
            Instant fromTs,
            Instant toTs,
            int page,
            int size
    );

    AdminAuditLogResponseDTO getLogById(UUID id);

    Page<AdminAuditLogResponseDTO> getMyActivity(UUID adminId, int page, int size);

    List<AdminAuditLogResponseDTO> getRecentActivity(UUID viewerAdminId, boolean fullAccess);
}
