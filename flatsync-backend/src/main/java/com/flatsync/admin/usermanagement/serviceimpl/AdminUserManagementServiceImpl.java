package com.flatsync.admin.usermanagement.serviceimpl;

import com.flatsync.admin.audit.enums.AuditOutcome;
import com.flatsync.admin.audit.service.AdminAuditService;
import com.flatsync.admin.configuration.service.PlatformSettingService;
import com.flatsync.admin.moderation.entity.ModerationAction;
import com.flatsync.admin.moderation.repository.ModerationActionRepository;
import com.flatsync.admin.usermanagement.requestdtos.ModerationReasonRequestDTO;
import com.flatsync.admin.usermanagement.requestdtos.SuspendUserRequestDTO;
import com.flatsync.admin.usermanagement.responsedtos.AdminUserDetailDTO;
import com.flatsync.admin.usermanagement.responsedtos.AdminUserRowDTO;
import com.flatsync.admin.usermanagement.service.AdminUserManagementService;
import com.flatsync.authentication.repository.AuthSessionRepository;
import com.flatsync.authentication.repository.RefreshTokenRepository;
import com.flatsync.exception.ForbiddenException;
import com.flatsync.exception.ResourceNotFoundException;
import com.flatsync.flatmate.repository.FlatmateDiscoveryProfileRepository;
import com.flatsync.listing.repository.ListingRepository;
import com.flatsync.moderation.repository.UserReportRepository;
import com.flatsync.notification.enums.NotificationCategory;
import com.flatsync.notification.enums.NotificationPriority;
import com.flatsync.notification.enums.NotificationType;
import com.flatsync.notification.event.NotificationEvent;
import com.flatsync.profile.entity.UserProfile;
import com.flatsync.profile.repository.UserProfileRepository;
import com.flatsync.user.entity.User;
import com.flatsync.user.enums.AccountStatus;
import com.flatsync.user.enums.Role;
import com.flatsync.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminUserManagementServiceImpl implements AdminUserManagementService {

    private final UserRepository userRepository;
    private final UserProfileRepository profileRepository;
    private final ListingRepository listingRepository;
    private final UserReportRepository reportRepository;
    private final FlatmateDiscoveryProfileRepository flatmateProfileRepository;
    private final ModerationActionRepository moderationActionRepository;
    private final AuthSessionRepository authSessionRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final AdminAuditService auditService;
    private final PlatformSettingService settingService;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    @Transactional(readOnly = true)
    public Page<AdminUserRowDTO> listUsers(
            String search, String status, Boolean emailVerified, String city,
            Instant fromDate, Instant toDate, String sort, int page, int size
    ) {
        String q = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
        String st = (status == null || status.isBlank() || "ALL".equalsIgnoreCase(status)) ? null : status.trim().toUpperCase(Locale.ROOT);
        String cityFilter = (city == null || city.isBlank() || "ALL".equalsIgnoreCase(city)) ? null : city.trim().toLowerCase(Locale.ROOT);

        // Strictly exclude platform administrator accounts from normal user management table
        List<User> normalUsers = userRepository.findAll().stream()
                .filter(u -> u.getRole() == Role.USER)
                .filter(u -> st == null || u.getAccountStatus().name().equals(st))
                .filter(u -> emailVerified == null || u.isEmailVerified() == emailVerified)
                .filter(u -> fromDate == null || (u.getCreatedAt() != null && !u.getCreatedAt().isBefore(fromDate)))
                .filter(u -> toDate == null || (u.getCreatedAt() != null && !u.getCreatedAt().isAfter(toDate)))
                .filter(u -> q.isEmpty()
                        || u.getFullName().toLowerCase(Locale.ROOT).contains(q)
                        || u.getEmail().toLowerCase(Locale.ROOT).contains(q))
                .toList();

        List<UUID> uids = normalUsers.stream().map(User::getId).toList();
        Map<UUID, UserProfile> profiles = new HashMap<>();
        if (!uids.isEmpty()) {
            profileRepository.findAllByUserIdInWithUser(uids).forEach(p -> profiles.put(p.getUser().getId(), p));
        }

        List<User> cityFiltered = cityFilter == null ? normalUsers : normalUsers.stream()
                .filter(u -> {
                    UserProfile p = profiles.get(u.getId());
                    return p != null && p.getCurrentCity() != null
                            && p.getCurrentCity().toLowerCase(Locale.ROOT).contains(cityFilter);
                }).toList();

        Comparator<User> cmp = "NAME".equalsIgnoreCase(sort)
                ? Comparator.comparing(u -> u.getFullName().toLowerCase(Locale.ROOT))
                : "LAST_ACTIVE".equalsIgnoreCase(sort)
                ? Comparator.comparing(User::getLastLoginAt, Comparator.nullsLast(Comparator.reverseOrder()))
                : Comparator.comparing(User::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder()));

        List<User> sorted = cityFiltered.stream().sorted(cmp).toList();
        int safeSize = Math.min(100, Math.max(1, size));
        int from = Math.min(page * safeSize, sorted.size());
        int to = Math.min(from + safeSize, sorted.size());
        List<User> slice = sorted.subList(from, to);

        Map<UUID, Long> listingCounts = new HashMap<>();
        listingRepository.findAll().forEach(l -> listingCounts.merge(l.getOwner().getId(), 1L, Long::sum));
        Map<UUID, Long> reportCounts = new HashMap<>();
        reportRepository.findAll().forEach(r -> {
            if (r.getReportedUser() != null) reportCounts.merge(r.getReportedUser().getId(), 1L, Long::sum);
        });

        List<AdminUserRowDTO> rows = slice.stream().map(u -> {
            UserProfile p = profiles.get(u.getId());
            return AdminUserRowDTO.builder()
                    .id(u.getId())
                    .fullName(u.getFullName())
                    .email(u.getEmail())
                    .avatarUrl(p != null && p.getProfileImageKey() != null ? "/api/v1/files/avatars/" + p.getProfileImageKey() : null)
                    .city(p != null ? p.getCurrentCity() : null)
                    .emailVerified(u.isEmailVerified())
                    .accountStatus(u.getAccountStatus())
                    .suspendedUntil(u.getSuspendedUntil())
                    .suspensionReason(u.getSuspensionReason())
                    .createdAt(u.getCreatedAt())
                    .lastLoginAt(u.getLastLoginAt())
                    .listingCount(listingCounts.getOrDefault(u.getId(), 0L))
                    .reportCount(reportCounts.getOrDefault(u.getId(), 0L))
                    .build();
        }).toList();

        return new PageImpl<>(rows, PageRequest.of(Math.max(0, page), safeSize), sorted.size());
    }

    @Override
    @Transactional(readOnly = true)
    public AdminUserDetailDTO getUserDetail(UUID userId) {
        User u = requireNormalUser(userId);
        UserProfile p = profileRepository.findByUserId(userId).orElse(null);
        boolean visible = flatmateProfileRepository.findByUserId(userId)
                .map(fp -> "VISIBLE".equals(fp.getVisibility().name()))
                .orElse(false);
        long listingCount = listingRepository.findAll().stream().filter(l -> l.getOwner().getId().equals(userId)).count();
        long reportCount = reportRepository.findAll().stream()
                .filter(r -> r.getReportedUser() != null && r.getReportedUser().getId().equals(userId)).count();
        List<ModerationAction> history = moderationActionRepository
                .findByTargetTypeAndTargetIdOrderByCreatedAtDesc("USER", userId);

        return AdminUserDetailDTO.builder()
                .id(u.getId())
                .fullName(u.getFullName())
                .email(u.getEmail())
                .phoneMasked(p != null ? maskPhone(p.getMobileNumber()) : null)
                .avatarUrl(p != null && p.getProfileImageKey() != null ? "/api/v1/files/avatars/" + p.getProfileImageKey() : null)
                .city(p != null ? p.getCurrentCity() : null)
                .emailVerified(u.isEmailVerified())
                .accountStatus(u.getAccountStatus())
                .discoveryVisible(visible)
                .suspendedUntil(u.getSuspendedUntil())
                .suspensionReason(u.getSuspensionReason())
                .createdAt(u.getCreatedAt())
                .lastLoginAt(u.getLastLoginAt())
                .listingCount(listingCount)
                .receivedReportCount(reportCount)
                .moderationHistory(history)
                .build();
    }

    @Override
    @Transactional
    public void warnUser(UUID adminId, UUID userId, ModerationReasonRequestDTO request) {
        User u = requireNormalUser(userId);
        moderationActionRepository.save(ModerationAction.builder()
                .administratorId(adminId)
                .targetType("USER")
                .targetId(userId)
                .actionType("USER_WARNING_ISSUED")
                .reason(request.getReason().trim())
                .internalNote(request.getInternalNote())
                .status("ACTIVE")
                .build());

        eventPublisher.publishEvent(NotificationEvent.builder()
                .recipientId(u.getId())
                .type(NotificationType.SECURITY_ALERT)
                .category(NotificationCategory.SYSTEM)
                .priority(NotificationPriority.HIGH)
                .title("Account warning")
                .message("FlatSync moderation issued a warning: " + request.getReason().trim())
                .referenceType("MODERATION")
                .referenceId(u.getId())
                .deduplicationKey("mod_warn:" + userId + ":" + Instant.now().toEpochMilli())
                .build());

        auditService.record(adminId, "USER_WARNING_ISSUED", "USER", userId,
                null, Map.of("action", "WARNING"), request.getReason(), AuditOutcome.SUCCESS);
    }

    @Override
    @Transactional
    public AdminUserDetailDTO suspendUser(UUID adminId, UUID userId, SuspendUserRequestDTO request) {
        User u = requireNormalUser(userId);
        String prev = u.getAccountStatus().name();
        Instant now = Instant.now();
        int hours = request.getDurationHours() != null && request.getDurationHours() > 0
                ? Math.min(request.getDurationHours(), 24 * 365)
                : settingService.getIntSetting("default_suspension_days", 7) * 24;
        Instant until = now.plus(Duration.ofHours(hours));

        u.setAccountStatus(AccountStatus.SUSPENDED);
        u.setSuspendedUntil(until);
        u.setSuspensionReason(request.getReason().trim());
        userRepository.save(u);

        // Immediately revoke active user sessions & refresh tokens (preserving financial/household/chat history!)
        authSessionRepository.revokeAllActiveByUserId(userId, now);
        refreshTokenRepository.revokeAllActiveByUserId(userId, now);

        moderationActionRepository.save(ModerationAction.builder()
                .administratorId(adminId)
                .targetType("USER")
                .targetId(userId)
                .actionType("USER_SUSPENDED")
                .reason(request.getReason().trim())
                .internalNote(request.getInternalNote())
                .startsAt(now)
                .expiresAt(until)
                .status("ACTIVE")
                .build());

        auditService.record(adminId, "USER_SUSPENDED", "USER", userId,
                Map.of("status", prev), Map.of("status", "SUSPENDED", "suspendedUntil", until.toString()),
                request.getReason(), AuditOutcome.SUCCESS);
        return getUserDetail(userId);
    }

    @Override
    @Transactional
    public AdminUserDetailDTO reactivateUser(UUID adminId, UUID userId, ModerationReasonRequestDTO request) {
        User u = requireNormalUser(userId);
        String prev = u.getAccountStatus().name();
        u.setAccountStatus(AccountStatus.ACTIVE);
        u.setSuspendedUntil(null);
        u.setSuspensionReason(null);
        userRepository.save(u);

        moderationActionRepository.save(ModerationAction.builder()
                .administratorId(adminId)
                .targetType("USER")
                .targetId(userId)
                .actionType("USER_REACTIVATED")
                .reason(request.getReason().trim())
                .internalNote(request.getInternalNote())
                .status("ACTIVE")
                .build());

        auditService.record(adminId, "USER_REACTIVATED", "USER", userId,
                Map.of("status", prev), Map.of("status", "ACTIVE"), request.getReason(), AuditOutcome.SUCCESS);
        return getUserDetail(userId);
    }

    @Override
    @Transactional
    public AdminUserDetailDTO deactivateUser(UUID adminId, UUID userId, ModerationReasonRequestDTO request) {
        User u = requireNormalUser(userId);
        String prev = u.getAccountStatus().name();
        Instant now = Instant.now();
        u.setAccountStatus(AccountStatus.DEACTIVATED);
        u.setDeactivatedAt(now);
        u.setSuspensionReason(request.getReason().trim());
        userRepository.save(u);

        authSessionRepository.revokeAllActiveByUserId(userId, now);
        refreshTokenRepository.revokeAllActiveByUserId(userId, now);

        moderationActionRepository.save(ModerationAction.builder()
                .administratorId(adminId)
                .targetType("USER")
                .targetId(userId)
                .actionType("USER_DEACTIVATED")
                .reason(request.getReason().trim())
                .internalNote(request.getInternalNote())
                .status("ACTIVE")
                .build());

        auditService.record(adminId, "USER_DEACTIVATED", "USER", userId,
                Map.of("status", prev), Map.of("status", "DEACTIVATED"), request.getReason(), AuditOutcome.SUCCESS);
        return getUserDetail(userId);
    }

    @Override
    @Transactional
    public void revokeSessions(UUID adminId, UUID userId) {
        requireNormalUser(userId);
        Instant now = Instant.now();
        authSessionRepository.revokeAllActiveByUserId(userId, now);
        refreshTokenRepository.revokeAllActiveByUserId(userId, now);
        auditService.record(adminId, "USER_SESSIONS_REVOKED", "USER", userId,
                null, null, "Sessions revoked by administrator", AuditOutcome.SUCCESS);
    }

    @Override
    @Scheduled(fixedDelay = 300_000)
    @Transactional
    public int expireTemporarySuspensions() {
        Instant now = Instant.now();
        List<User> expired = userRepository.findExpiredSuspensions(now);
        int count = 0;
        for (User u : expired) {
            u.setAccountStatus(AccountStatus.ACTIVE);
            u.setSuspendedUntil(null);
            u.setSuspensionReason(null);
            userRepository.save(u);
            count++;
        }
        if (count > 0) {
            log.info("Expired {} temporary user suspensions automatically.", count);
        }
        return count;
    }

    private User requireNormalUser(UUID userId) {
        User u = userRepository.findByIdForUpdate(userId)
                .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "User not found."));
        if (u.getRole().isPlatformAdmin()) {
            throw new ForbiddenException("ADMIN_PROTECTED",
                    "Platform administrator accounts cannot be modified via normal user management.");
        }
        return u;
    }

    private String maskPhone(String phone) {
        if (phone == null || phone.isBlank()) return null;
        String clean = phone.trim();
        if (clean.length() <= 4) return "****";
        return "******" + clean.substring(clean.length() - 4);
    }
}
