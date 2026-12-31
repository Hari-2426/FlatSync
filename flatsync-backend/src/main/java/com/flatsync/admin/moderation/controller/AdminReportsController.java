package com.flatsync.admin.moderation.controller;

import com.flatsync.admin.audit.enums.AuditOutcome;
import com.flatsync.admin.audit.service.AdminAuditService;
import com.flatsync.admin.moderation.entity.ModerationAction;
import com.flatsync.admin.moderation.entity.ModerationCase;
import com.flatsync.admin.moderation.repository.ModerationActionRepository;
import com.flatsync.admin.moderation.repository.ModerationCaseRepository;
import com.flatsync.admin.moderation.requestdtos.ReportActionRequestDTO;
import com.flatsync.common.responsedtos.ApiResponseDTO;
import com.flatsync.exception.BadRequestException;
import com.flatsync.exception.ResourceNotFoundException;
import com.flatsync.moderation.entity.UserReport;
import com.flatsync.moderation.enums.ReportStatus;
import com.flatsync.moderation.repository.UserReportRepository;
import com.flatsync.notification.enums.NotificationCategory;
import com.flatsync.notification.enums.NotificationPriority;
import com.flatsync.notification.enums.NotificationType;
import com.flatsync.notification.event.NotificationEvent;
import com.flatsync.user.entity.User;
import com.flatsync.user.repository.UserRepository;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
@Tag(name = "Admin — Reports & Moderation", description = "Report triage, investigation cases, and auditable moderation history")
@SecurityRequirement(name = "bearerAuth")
public class AdminReportsController {

    private final UserReportRepository reportRepository;
    private final ModerationCaseRepository caseRepository;
    private final ModerationActionRepository actionRepository;
    private final UserRepository userRepository;
    private final AdminAuditService auditService;
    private final ApplicationEventPublisher eventPublisher;

    @GetMapping("/reports")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponseDTO<Page<Map<String, Object>>>> listReports(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String priority,
            @RequestParam(required = false) String targetType,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size
    ) {
        String stF = norm(status);
        String prF = norm(priority);
        String ttF = norm(targetType);
        String catF = norm(category);
        String q = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);

        List<UserReport> all = reportRepository.findAll();
        Map<UUID, String> names = new HashMap<>();
        userRepository.findAll().forEach(u -> names.put(u.getId(), u.getFullName()));

        List<Map<String, Object>> rows = all.stream()
                .filter(r -> stF == null || r.getStatus().name().equals(stF)
                        || ("OPEN".equals(stF) && r.getStatus() == ReportStatus.PENDING))
                .filter(r -> prF == null || prF.equals(r.getPriority()))
                .filter(r -> ttF == null || ttF.equals(r.getTargetType()))
                .filter(r -> catF == null || r.getReason().name().equals(catF))
                .filter(r -> q.isEmpty()
                        || (r.getDescription() != null && r.getDescription().toLowerCase(Locale.ROOT).contains(q))
                        || r.getReason().name().toLowerCase(Locale.ROOT).contains(q)
                        || (r.getReportedUser() != null && r.getReportedUser().getFullName().toLowerCase(Locale.ROOT).contains(q)))
                .sorted(Comparator.comparing(UserReport::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(r -> toRow(r, names))
                .toList();

        int safeSize = Math.min(100, Math.max(1, size));
        int from = Math.min(page * safeSize, rows.size());
        int to = Math.min(from + safeSize, rows.size());
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore().cachePrivate())
                .body(ApiResponseDTO.ok("Reports fetched", new PageImpl<>(rows.subList(from, to), PageRequest.of(Math.max(0, page), safeSize), rows.size())));
    }

    @GetMapping("/reports/{id}")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponseDTO<Map<String, Object>>> getReport(@PathVariable UUID id) {
        UserReport r = reportRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("REPORT_NOT_FOUND", "Report not found."));
        Map<UUID, String> names = new HashMap<>();
        userRepository.findAll().forEach(u -> names.put(u.getId(), u.getFullName()));
        Map<String, Object> dto = new LinkedHashMap<>(toRow(r, names));
        dto.put("description", r.getDescription());
        dto.put("resolutionNote", r.getResolutionNote());
        ModerationCase mc = caseRepository.findByReportId(id).orElse(null);
        dto.put("internalNotes", mc != null ? mc.getInternalNotes() : null);
        dto.put("priorActions", actionRepository.findByTargetTypeAndTargetIdOrderByCreatedAtDesc(
                r.getTargetType(), r.getTargetId() != null ? r.getTargetId() : r.getReportedUser().getId()));
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore().cachePrivate())
                .body(ApiResponseDTO.ok("Report fetched", dto));
    }

    @PostMapping("/reports/{id}/assign")
    @Transactional
    public ResponseEntity<ApiResponseDTO<Map<String, Object>>> assign(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @RequestBody(required = false) ReportActionRequestDTO request
    ) {
        UUID actingId = UUID.fromString(jwt.getSubject());
        UUID targetAdminId = (request != null && request.getAssignToAdminId() != null) ? request.getAssignToAdminId() : actingId;
        UserReport r = reportRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("REPORT_NOT_FOUND", "Report not found."));
        r.setAssignedAdminId(targetAdminId);
        if (r.getStatus() == ReportStatus.PENDING) r.setStatus(ReportStatus.UNDER_REVIEW);
        reportRepository.save(r);
        upsertCase(r, targetAdminId, request != null ? request.getInternalNote() : null, "UNDER_REVIEW", null);
        auditService.record(actingId, "REPORT_ASSIGNED", "REPORT", id, null, Map.of("assignedTo", targetAdminId.toString()), null, AuditOutcome.SUCCESS);
        return getReport(id);
    }

    @PostMapping("/reports/{id}/review")
    @Transactional
    public ResponseEntity<ApiResponseDTO<Map<String, Object>>> review(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @RequestBody(required = false) ReportActionRequestDTO request
    ) {
        UUID adminId = UUID.fromString(jwt.getSubject());
        UserReport r = reportRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("REPORT_NOT_FOUND", "Report not found."));
        if (r.getStatus() == ReportStatus.RESOLVED || r.getStatus() == ReportStatus.DISMISSED) {
            throw new BadRequestException("REPORT_CLOSED", "This report is already closed.");
        }
        r.setStatus(ReportStatus.UNDER_REVIEW);
        if (r.getAssignedAdminId() == null) r.setAssignedAdminId(adminId);
        reportRepository.save(r);
        upsertCase(r, r.getAssignedAdminId(), request != null ? request.getInternalNote() : null, "UNDER_REVIEW", null);
        return getReport(id);
    }

    @PostMapping("/reports/{id}/resolve")
    @Transactional
    public ResponseEntity<ApiResponseDTO<Map<String, Object>>> resolve(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @Valid @RequestBody ReportActionRequestDTO request
    ) {
        return closeReport(UUID.fromString(jwt.getSubject()), id, ReportStatus.RESOLVED, "REPORT_RESOLVED", request);
    }

    @PostMapping("/reports/{id}/dismiss")
    @Transactional
    public ResponseEntity<ApiResponseDTO<Map<String, Object>>> dismiss(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id,
            @Valid @RequestBody ReportActionRequestDTO request
    ) {
        return closeReport(UUID.fromString(jwt.getSubject()), id, ReportStatus.DISMISSED, "REPORT_DISMISSED", request);
    }

    @GetMapping("/moderation-history")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponseDTO<Page<Map<String, Object>>>> moderationHistory(
            @RequestParam(required = false) String targetType,
            @RequestParam(required = false) String actionType,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size
    ) {
        Page<ModerationAction> p = actionRepository.search(norm(targetType), norm(actionType), norm(status),
                PageRequest.of(Math.max(0, page), Math.min(100, Math.max(1, size))));
        Map<UUID, String> names = new HashMap<>();
        userRepository.findAll().forEach(u -> names.put(u.getId(), u.getFullName()));
        Page<Map<String, Object>> out = p.map(a -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", a.getId());
            m.put("administratorName", names.getOrDefault(a.getAdministratorId(), "Administrator"));
            m.put("targetType", a.getTargetType());
            m.put("targetId", a.getTargetId());
            m.put("actionType", a.getActionType());
            m.put("reason", a.getReason());
            m.put("status", a.getStatus());
            m.put("expiresAt", a.getExpiresAt());
            m.put("createdAt", a.getCreatedAt());
            m.put("reversedAt", a.getReversedAt());
            return m;
        });
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore().cachePrivate())
                .body(ApiResponseDTO.ok("Moderation history fetched", out));
    }

    @PostMapping("/moderation-history/{actionId}/reverse")
    @Transactional
    public ResponseEntity<ApiResponseDTO<Void>> reverseAction(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID actionId,
            @RequestBody(required = false) ReportActionRequestDTO request
    ) {
        UUID adminId = UUID.fromString(jwt.getSubject());
        ModerationAction a = actionRepository.findById(actionId)
                .orElseThrow(() -> new ResourceNotFoundException("ACTION_NOT_FOUND", "Moderation action not found."));
        if (!"ACTIVE".equals(a.getStatus())) {
            throw new BadRequestException("ALREADY_REVERSED", "Only active moderation actions can be reversed.");
        }
        a.setStatus("REVERSED");
        a.setReversedAt(Instant.now());
        a.setReversedBy(adminId);
        actionRepository.save(a);
        auditService.record(adminId, "MODERATION_ACTION_REVERSED", a.getTargetType(), a.getTargetId(),
                Map.of("actionId", actionId.toString(), "status", "ACTIVE"),
                Map.of("actionId", actionId.toString(), "status", "REVERSED"),
                request != null ? request.getResolution() : "Reversed by administrator", AuditOutcome.SUCCESS);
        return ResponseEntity.ok(ApiResponseDTO.ok("Moderation action reversed", null));
    }

    private ResponseEntity<ApiResponseDTO<Map<String, Object>>> closeReport(
            UUID adminId, UUID id, ReportStatus nextStatus, String actionType, ReportActionRequestDTO request
    ) {
        UserReport r = reportRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("REPORT_NOT_FOUND", "Report not found."));
        if (r.getStatus() == ReportStatus.RESOLVED || r.getStatus() == ReportStatus.DISMISSED) {
            throw new BadRequestException("REPORT_CLOSED", "This report has already been resolved or dismissed.");
        }
        String res = (request.getResolution() != null && !request.getResolution().isBlank())
                ? request.getResolution().trim()
                : (nextStatus == ReportStatus.RESOLVED ? "Reviewed and resolved." : "Reviewed and dismissed.");

        Instant now = Instant.now();
        String prev = r.getStatus().name();
        r.setStatus(nextStatus);
        r.setResolvedBy(adminId);
        r.setResolvedAt(now);
        r.setResolutionNote(res);
        reportRepository.save(r);

        upsertCase(r, adminId, request.getInternalNote(), nextStatus.name(), res);
        actionRepository.save(ModerationAction.builder()
                .administratorId(adminId)
                .targetType(r.getTargetType())
                .targetId(r.getTargetId() != null ? r.getTargetId() : r.getReportedUser().getId())
                .reportId(r.getId())
                .actionType(actionType)
                .reason(res)
                .internalNote(request.getInternalNote())
                .status("ACTIVE")
                .build());

        // Privacy-safe update to reporter (never leaks internal notes or other user's personal info)
        if (r.getReporter() != null) {
            eventPublisher.publishEvent(NotificationEvent.builder()
                    .recipientId(r.getReporter().getId())
                    .type(NotificationType.SYSTEM_ANNOUNCEMENT)
                    .category(NotificationCategory.SYSTEM)
                    .priority(NotificationPriority.NORMAL)
                    .title("Report update")
                    .message("Your report has been reviewed and marked as " + nextStatus.name().toLowerCase(Locale.ENGLISH) + ".")
                    .referenceType("REPORT")
                    .referenceId(r.getId())
                    .deduplicationKey("report_closed:" + r.getId())
                    .build());
        }

        auditService.record(adminId, actionType, "REPORT", id,
                Map.of("status", prev), Map.of("status", nextStatus.name()), res, AuditOutcome.SUCCESS);
        return getReport(id);
    }

    private void upsertCase(UserReport r, UUID adminId, String internalNote, String status, String resolution) {
        ModerationCase mc = caseRepository.findByReportId(r.getId()).orElseGet(() -> ModerationCase.builder()
                .reportId(r.getId())
                .targetType(r.getTargetType())
                .targetId(r.getTargetId() != null ? r.getTargetId() : r.getReportedUser().getId())
                .priority(r.getPriority())
                .build());
        mc.setAssignedAdminId(adminId);
        mc.setStatus(status);
        if (internalNote != null && !internalNote.isBlank()) mc.setInternalNotes(internalNote.trim());
        if (resolution != null) {
            mc.setResolution(resolution);
            mc.setResolvedAt(Instant.now());
        }
        caseRepository.save(mc);
    }

    private Map<String, Object> toRow(UserReport r, Map<UUID, String> names) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", r.getId());
        m.put("targetType", r.getTargetType());
        m.put("targetId", r.getTargetId() != null ? r.getTargetId() : (r.getReportedUser() != null ? r.getReportedUser().getId() : null));
        m.put("reportedEntityName", r.getReportedUser() != null ? r.getReportedUser().getFullName() : "—");
        m.put("category", r.getReason().name());
        m.put("priority", r.getPriority());
        m.put("status", r.getStatus() == ReportStatus.PENDING ? "OPEN" : r.getStatus().name());
        m.put("assignedAdminId", r.getAssignedAdminId());
        m.put("assignedAdminName", r.getAssignedAdminId() != null ? names.getOrDefault(r.getAssignedAdminId(), "Admin") : null);
        m.put("createdAt", r.getCreatedAt());
        m.put("resolvedAt", r.getResolvedAt());
        return m;
    }

    private String norm(String v) {
        return (v == null || v.isBlank() || "ALL".equalsIgnoreCase(v)) ? null : v.trim().toUpperCase(Locale.ROOT);
    }
}
