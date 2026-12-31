package com.flatsync.admin.audit.serviceimpl;

import com.flatsync.admin.audit.entity.AdminAuditLog;
import com.flatsync.admin.audit.enums.AuditOutcome;
import com.flatsync.admin.audit.repository.AdminAuditLogRepository;
import com.flatsync.admin.audit.responsedtos.AdminAuditLogResponseDTO;
import com.flatsync.admin.audit.service.AdminAuditService;
import com.flatsync.exception.ResourceNotFoundException;
import com.flatsync.user.entity.User;
import com.flatsync.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminAuditServiceImpl implements AdminAuditService {

    private static final Set<String> FORBIDDEN_KEYS = Set.of(
            "password", "passwordhash", "password_hash", "otp", "otphash", "otp_hash",
            "token", "accesstoken", "refreshtoken", "sessiontoken", "tokenhash", "secret",
            "cookie", "authorization", "rawtoken", "invitationtoken"
    );

    private final AdminAuditLogRepository auditLogRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(
            UUID administratorId,
            String actionType,
            String targetType,
            UUID targetId,
            Map<String, Object> beforeSnapshot,
            Map<String, Object> afterSnapshot,
            String reason,
            AuditOutcome outcome
    ) {
        try {
            AdminAuditLog entry = AdminAuditLog.builder()
                    .administratorId(administratorId)
                    .actionType(actionType)
                    .targetType(targetType)
                    .targetId(targetId)
                    .beforeSnapshot(sanitizeSnapshot(beforeSnapshot))
                    .afterSnapshot(sanitizeSnapshot(afterSnapshot))
                    .reason(truncate(reason, 500))
                    .outcome(outcome != null ? outcome : AuditOutcome.SUCCESS)
                    .correlationId(UUID.randomUUID().toString())
                    .build();
            auditLogRepository.save(entry);
        } catch (Exception ex) {
            log.warn("Failed to persist admin audit log action={}: {}", actionType, ex.getMessage());
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AdminAuditLogResponseDTO> searchLogs(
            UUID adminId, String actionType, String targetType, Instant fromTs, Instant toTs, int page, int size
    ) {
        int safeSize = Math.min(100, Math.max(1, size));
        Page<AdminAuditLog> raw = auditLogRepository.search(
                adminId, blankToNull(actionType), blankToNull(targetType), fromTs, toTs,
                PageRequest.of(Math.max(0, page), safeSize));
        Map<UUID, User> users = loadUsers(raw.getContent());
        return raw.map(l -> toDto(l, users));
    }

    @Override
    @Transactional(readOnly = true)
    public AdminAuditLogResponseDTO getLogById(UUID id) {
        AdminAuditLog log = auditLogRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("AUDIT_LOG_NOT_FOUND", "Audit log entry not found."));
        Map<UUID, User> users = loadUsers(List.of(log));
        return toDto(log, users);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AdminAuditLogResponseDTO> getMyActivity(UUID adminId, int page, int size) {
        int safeSize = Math.min(100, Math.max(1, size));
        Page<AdminAuditLog> raw = auditLogRepository.findByAdministratorIdOrderByCreatedAtDesc(
                adminId, PageRequest.of(Math.max(0, page), safeSize));
        Map<UUID, User> users = loadUsers(raw.getContent());
        return raw.map(l -> toDto(l, users));
    }

    @Override
    @Transactional(readOnly = true)
    public List<AdminAuditLogResponseDTO> getRecentActivity(UUID viewerAdminId, boolean fullAccess) {
        List<AdminAuditLog> logs = fullAccess
                ? auditLogRepository.findTop10ByOrderByCreatedAtDesc()
                : auditLogRepository.findTop10ByAdministratorIdOrderByCreatedAtDesc(viewerAdminId);
        Map<UUID, User> users = loadUsers(logs);
        return logs.stream().map(l -> toDto(l, users)).toList();
    }

    private Map<UUID, User> loadUsers(List<AdminAuditLog> logs) {
        List<UUID> ids = logs.stream()
                .map(AdminAuditLog::getAdministratorId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        Map<UUID, User> map = new HashMap<>();
        if (!ids.isEmpty()) {
            userRepository.findAllById(ids).forEach(u -> map.put(u.getId(), u));
        }
        return map;
    }

    private AdminAuditLogResponseDTO toDto(AdminAuditLog l, Map<UUID, User> users) {
        User u = l.getAdministratorId() != null ? users.get(l.getAdministratorId()) : null;
        return AdminAuditLogResponseDTO.builder()
                .id(l.getId())
                .administratorId(l.getAdministratorId())
                .administratorName(u != null ? u.getFullName() : "System")
                .administratorEmail(u != null ? u.getEmail() : null)
                .actionType(l.getActionType())
                .targetType(l.getTargetType())
                .targetId(l.getTargetId())
                .beforeSnapshot(l.getBeforeSnapshot())
                .afterSnapshot(l.getAfterSnapshot())
                .reason(l.getReason())
                .outcome(l.getOutcome())
                .correlationId(l.getCorrelationId())
                .createdAt(l.getCreatedAt())
                .build();
    }

    private Map<String, Object> sanitizeSnapshot(Map<String, Object> raw) {
        if (raw == null || raw.isEmpty()) return null;
        Map<String, Object> clean = new LinkedHashMap<>();
        for (Map.Entry<String, Object> e : raw.entrySet()) {
            if (e.getKey() == null) continue;
            String low = e.getKey().toLowerCase(Locale.ROOT).replace("-", "").replace("_", "");
            if (FORBIDDEN_KEYS.contains(low) || low.contains("password") || low.contains("secret") || low.contains("otp") || low.contains("token")) {
                clean.put(e.getKey(), "[REDACTED]");
            } else {
                clean.put(e.getKey(), e.getValue());
            }
        }
        return clean;
    }

    private String blankToNull(String v) {
        return (v == null || v.isBlank()) ? null : v.trim();
    }

    private String truncate(String v, int max) {
        if (v == null) return null;
        String t = v.trim();
        return t.length() > max ? t.substring(0, max) : t;
    }
}
