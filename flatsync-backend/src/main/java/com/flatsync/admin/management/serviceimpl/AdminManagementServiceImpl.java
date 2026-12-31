package com.flatsync.admin.management.serviceimpl;

import com.flatsync.admin.audit.enums.AuditOutcome;
import com.flatsync.admin.audit.service.AdminAuditService;
import com.flatsync.admin.authentication.service.AdminAuthService;
import com.flatsync.admin.authentication.validator.AdminAuthValidator;
import com.flatsync.admin.configuration.service.PlatformSettingService;
import com.flatsync.admin.management.entity.AdminInvitation;
import com.flatsync.admin.management.repository.AdminInvitationRepository;
import com.flatsync.admin.management.requestdtos.AdminReasonRequestDTO;
import com.flatsync.admin.management.requestdtos.CreateAdminRequestDTO;
import com.flatsync.admin.management.responsedtos.AdminAccountResponseDTO;
import com.flatsync.admin.management.service.AdminManagementService;
import com.flatsync.authentication.exception.ConflictException;
import com.flatsync.exception.BadRequestException;
import com.flatsync.exception.ForbiddenException;
import com.flatsync.exception.ResourceNotFoundException;
import com.flatsync.integration.email.service.EmailService;
import com.flatsync.user.entity.User;
import com.flatsync.user.enums.AccountStatus;
import com.flatsync.user.enums.Role;
import com.flatsync.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminManagementServiceImpl implements AdminManagementService {

    private final UserRepository userRepository;
    private final AdminInvitationRepository invitationRepository;
    private final PasswordEncoder passwordEncoder;
    private final AdminAuthValidator validator;
    private final AdminAuthService adminAuthService;
    private final EmailService emailService;
    private final AdminAuditService auditService;
    private final PlatformSettingService settingService;

    @Value("${app.admin-frontend-url:http://localhost:5174}")
    private String adminFrontendUrl;

    @Value("${app.security.admin.invitation-expiry-hours:24}")
    private int defaultExpiryHours;

    @Override
    @Transactional(readOnly = true)
    public Page<AdminAccountResponseDTO> listAdministrators(String search, String status, int page, int size) {
        String q = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
        String st = status == null || status.isBlank() || "ALL".equalsIgnoreCase(status)
                ? null : status.trim().toUpperCase(Locale.ROOT);

        List<User> allAdmins = userRepository.findAll().stream()
                .filter(u -> u.getRole() == Role.ADMIN || u.getRole() == Role.SUPER_ADMIN)
                .filter(u -> st == null || u.getAccountStatus().name().equals(st))
                .filter(u -> q.isEmpty()
                        || u.getFullName().toLowerCase(Locale.ROOT).contains(q)
                        || u.getEmail().toLowerCase(Locale.ROOT).contains(q))
                .sorted(Comparator.comparing((User u) -> u.getRole() == Role.SUPER_ADMIN ? 0 : 1)
                        .thenComparing(User::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();

        int safeSize = Math.min(100, Math.max(1, size));
        int from = Math.min(page * safeSize, allAdmins.size());
        int to = Math.min(from + safeSize, allAdmins.size());
        List<User> slice = allAdmins.subList(from, to);

        Map<UUID, User> creators = loadCreators(slice);
        List<AdminAccountResponseDTO> dtos = slice.stream()
                .map(u -> toDto(u, creators.get(u.getCreatedByAdminId()),
                        invitationRepository.findPendingByAdminId(u.getId()).orElse(null)))
                .toList();

        return new PageImpl<>(dtos, PageRequest.of(Math.max(0, page), safeSize), allAdmins.size());
    }

    @Override
    @Transactional(readOnly = true)
    public AdminAccountResponseDTO getAdministrator(UUID adminId) {
        User u = requireAdminTarget(adminId, true);
        User creator = u.getCreatedByAdminId() != null ? userRepository.findById(u.getCreatedByAdminId()).orElse(null) : null;
        return toDto(u, creator, invitationRepository.findPendingByAdminId(u.getId()).orElse(null));
    }

    @Override
    @Transactional
    public AdminAccountResponseDTO createAdministrator(UUID superAdminId, CreateAdminRequestDTO request) {
        String email = validator.normalizeEmail(request.getEmail());
        String fullName = validator.normalizeName(request.getFullName());

        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("EMAIL_ALREADY_EXISTS",
                    "An account with this email address already exists. Existing accounts cannot be silently converted to administrators.");
        }

        User superAdmin = userRepository.findById(superAdminId)
                .orElseThrow(() -> new ResourceNotFoundException("ADMIN_NOT_FOUND", "Super Admin not found."));

        // Role is strictly fixed to ADMIN server-side — never accept SUPER_ADMIN creation via API
        String unguessablePlaceholder = passwordEncoder.encode(validator.generateOpaqueToken() + "!Aa1");
        User admin = userRepository.saveAndFlush(User.builder()
                .fullName(fullName)
                .email(email)
                .passwordHash(unguessablePlaceholder)
                .role(Role.ADMIN)
                .accountStatus(AccountStatus.PENDING_ACTIVATION)
                .emailVerified(false)
                .mustChangePassword(false)
                .createdByAdminId(superAdminId)
                .build());

        AdminInvitation inv = issueInvitation(admin, superAdmin);

        auditService.record(superAdminId, "ADMIN_INVITATION_CREATED", "ADMIN", admin.getId(),
                null, Map.of("role", "ADMIN", "status", "PENDING_ACTIVATION", "deliveryFailed", inv.isDeliveryFailed()),
                "Administrator invited", AuditOutcome.SUCCESS);

        return toDto(admin, superAdmin, inv);
    }

    @Override
    @Transactional
    public AdminAccountResponseDTO resendInvitation(UUID superAdminId, UUID adminId) {
        User admin = requireAdminTarget(adminId, false);
        if (admin.getAccountStatus() != AccountStatus.PENDING_ACTIVATION) {
            throw new BadRequestException("ALREADY_ACTIVATED", "Only pending administrators can receive a new invitation.");
        }
        User superAdmin = userRepository.findById(superAdminId).orElseThrow();
        invitationRepository.revokePendingForAdmin(adminId, Instant.now());

        AdminInvitation inv = issueInvitation(admin, superAdmin);
        auditService.record(superAdminId, "ADMIN_INVITATION_RESENT", "ADMIN", adminId,
                null, Map.of("deliveryFailed", inv.isDeliveryFailed()), "Resent activation invitation", AuditOutcome.SUCCESS);
        return toDto(admin, superAdmin, inv);
    }

    @Override
    @Transactional
    public void revokeInvitation(UUID superAdminId, UUID adminId) {
        User admin = requireAdminTarget(adminId, false);
        int revoked = invitationRepository.revokePendingForAdmin(adminId, Instant.now());
        if (revoked == 0) {
            throw new BadRequestException("NO_PENDING_INVITATION", "No pending invitation found for this administrator.");
        }
        auditService.record(superAdminId, "ADMIN_INVITATION_REVOKED", "ADMIN", adminId,
                Map.of("invitationStatus", "PENDING"), Map.of("invitationStatus", "REVOKED"),
                "Invitation revoked by Super Admin", AuditOutcome.SUCCESS);
    }

    @Override
    @Transactional
    public AdminAccountResponseDTO suspendAdministrator(UUID superAdminId, UUID adminId, AdminReasonRequestDTO request) {
        User admin = requireAdminTarget(adminId, false);
        if (admin.getAccountStatus() == AccountStatus.DEACTIVATED) {
            throw new BadRequestException("ACCOUNT_DEACTIVATED", "Deactivated administrators cannot be suspended.");
        }
        String prev = admin.getAccountStatus().name();
        admin.setAccountStatus(AccountStatus.SUSPENDED);
        admin.setSuspensionReason(request.getReason().trim());
        userRepository.save(admin);

        adminAuthService.revokeAllSessionsForAdmin(adminId, "ADMIN_SUSPENDED");
        emailService.sendAdminAccountSuspendedEmail(admin.getEmail(), admin.getFullName(), request.getReason().trim());
        auditService.record(superAdminId, "ADMIN_SUSPENDED", "ADMIN", adminId,
                Map.of("status", prev), Map.of("status", "SUSPENDED"), request.getReason(), AuditOutcome.SUCCESS);
        return toDto(admin, null, null);
    }

    @Override
    @Transactional
    public AdminAccountResponseDTO reactivateAdministrator(UUID superAdminId, UUID adminId) {
        User admin = requireAdminTarget(adminId, false);
        if (admin.getAccountStatus() != AccountStatus.SUSPENDED) {
            throw new BadRequestException("NOT_SUSPENDED", "Only suspended administrators can be reactivated.");
        }
        admin.setAccountStatus(AccountStatus.ACTIVE);
        admin.setSuspensionReason(null);
        userRepository.save(admin);

        emailService.sendAdminAccountReactivatedEmail(admin.getEmail(), admin.getFullName());
        auditService.record(superAdminId, "ADMIN_REACTIVATED", "ADMIN", adminId,
                Map.of("status", "SUSPENDED"), Map.of("status", "ACTIVE"), "Reactivated by Super Admin", AuditOutcome.SUCCESS);
        return toDto(admin, null, null);
    }

    @Override
    @Transactional
    public void revokeSessions(UUID superAdminId, UUID adminId) {
        requireAdminTarget(adminId, false);
        adminAuthService.revokeAllSessionsForAdmin(adminId, "SUPER_ADMIN_REVOKED");
        auditService.record(superAdminId, "ADMIN_SESSIONS_REVOKED", "ADMIN", adminId,
                null, null, "Active sessions revoked by Super Admin", AuditOutcome.SUCCESS);
    }

    @Override
    @Transactional
    public AdminAccountResponseDTO deactivateAdministrator(UUID superAdminId, UUID adminId, AdminReasonRequestDTO request) {
        User admin = requireAdminTarget(adminId, false);
        String prev = admin.getAccountStatus().name();
        admin.setAccountStatus(AccountStatus.DEACTIVATED);
        admin.setDeactivatedAt(Instant.now());
        admin.setSuspensionReason(request.getReason().trim());
        userRepository.save(admin);

        invitationRepository.revokePendingForAdmin(adminId, Instant.now());
        adminAuthService.revokeAllSessionsForAdmin(adminId, "ADMIN_DEACTIVATED");
        auditService.record(superAdminId, "ADMIN_DEACTIVATED", "ADMIN", adminId,
                Map.of("status", prev), Map.of("status", "DEACTIVATED"), request.getReason(), AuditOutcome.SUCCESS);
        return toDto(admin, null, null);
    }

    private AdminInvitation issueInvitation(User admin, User inviter) {
        int expiryHours = settingService.getIntSetting("admin_invitation_expiry_hours", defaultExpiryHours);
        String rawToken = validator.generateOpaqueToken();
        Instant now = Instant.now();
        AdminInvitation inv = AdminInvitation.builder()
                .administrator(admin)
                .invitedBy(inviter)
                .tokenHash(validator.sha256(rawToken))
                .status("PENDING")
                .expiresAt(now.plus(Duration.ofHours(expiryHours)))
                .build();

        // Never log raw invitation token
        String baseUrl = adminFrontendUrl.endsWith("/") ? adminFrontendUrl.substring(0, adminFrontendUrl.length() - 1) : adminFrontendUrl;
        String activationUrl = baseUrl + "/activate?token=" + rawToken;

        try {
            emailService.sendAdminInvitationEmail(admin.getEmail(), admin.getFullName(), activationUrl, expiryHours);
        } catch (Exception ex) {
            inv.setDeliveryFailed(true);
            inv.setDeliveryError("Email delivery failed. You can safely resend the invitation.");
            log.warn("Admin invitation email delivery failed for adminId={}", admin.getId());
        }

        return invitationRepository.save(inv);
    }

    private User requireAdminTarget(UUID adminId, boolean allowSuperAdmin) {
        User u = userRepository.findById(adminId)
                .orElseThrow(() -> new ResourceNotFoundException("ADMIN_NOT_FOUND", "Administrator not found."));
        if (!u.getRole().isPlatformAdmin()) {
            throw new ResourceNotFoundException("ADMIN_NOT_FOUND", "Administrator not found.");
        }
        if (!allowSuperAdmin && u.getRole() == Role.SUPER_ADMIN) {
            throw new ForbiddenException("SUPER_ADMIN_PROTECTED",
                    "The Super Admin account cannot be modified through administrator management endpoints.");
        }
        return u;
    }

    private Map<UUID, User> loadCreators(List<User> list) {
        List<UUID> ids = list.stream().map(User::getCreatedByAdminId).filter(Objects::nonNull).distinct().toList();
        Map<UUID, User> map = new HashMap<>();
        if (!ids.isEmpty()) userRepository.findAllById(ids).forEach(u -> map.put(u.getId(), u));
        return map;
    }

    private AdminAccountResponseDTO toDto(User u, User creator, AdminInvitation pendingInv) {
        return AdminAccountResponseDTO.builder()
                .id(u.getId())
                .fullName(u.getFullName())
                .email(u.getEmail())
                .role(u.getRole())
                .accountStatus(u.getAccountStatus())
                .emailVerified(u.isEmailVerified())
                .createdByName(creator != null ? creator.getFullName() : (u.getRole() == Role.SUPER_ADMIN ? "System Bootstrap" : "Super Admin"))
                .invitationSentAt(pendingInv != null ? pendingInv.getCreatedAt() : null)
                .invitationExpiresAt(pendingInv != null ? pendingInv.getExpiresAt() : null)
                .invitationStatus(pendingInv != null ? pendingInv.getStatus() : null)
                .deliveryFailed(pendingInv != null && pendingInv.isDeliveryFailed())
                .deliveryError(pendingInv != null ? pendingInv.getDeliveryError() : null)
                .lastLoginAt(u.getLastLoginAt())
                .createdAt(u.getCreatedAt())
                .suspensionReason(u.getSuspensionReason())
                .build();
    }
}
