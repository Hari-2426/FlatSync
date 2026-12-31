package com.flatsync.admin.authentication.serviceimpl;

import com.flatsync.admin.audit.enums.AuditOutcome;
import com.flatsync.admin.audit.service.AdminAuditService;
import com.flatsync.admin.authentication.constants.AdminAuthConstants;
import com.flatsync.admin.authentication.entity.AdminPasswordResetToken;
import com.flatsync.admin.authentication.entity.AdminRefreshToken;
import com.flatsync.admin.authentication.entity.AdminSession;
import com.flatsync.admin.authentication.repository.AdminPasswordResetTokenRepository;
import com.flatsync.admin.authentication.repository.AdminRefreshTokenRepository;
import com.flatsync.admin.authentication.repository.AdminSessionRepository;
import com.flatsync.admin.authentication.requestdtos.AdminActivateRequestDTO;
import com.flatsync.admin.authentication.requestdtos.AdminChangeInitialPasswordRequestDTO;
import com.flatsync.admin.authentication.requestdtos.AdminChangePasswordRequestDTO;
import com.flatsync.admin.authentication.requestdtos.AdminEmailRequestDTO;
import com.flatsync.admin.authentication.requestdtos.AdminLoginRequestDTO;
import com.flatsync.admin.authentication.requestdtos.AdminResetPasswordRequestDTO;
import com.flatsync.admin.authentication.requestdtos.AdminUpdateProfileRequestDTO;
import com.flatsync.admin.authentication.requestdtos.AdminVerifyOtpRequestDTO;
import com.flatsync.admin.authentication.responsedtos.AdminAuthSessionResponseDTO;
import com.flatsync.admin.authentication.responsedtos.AdminInvitationPreviewDTO;
import com.flatsync.admin.authentication.responsedtos.AdminOtpChallengeDTO;
import com.flatsync.admin.authentication.responsedtos.AdminSessionDTO;
import com.flatsync.admin.authentication.responsedtos.AdminUserSummaryDTO;
import com.flatsync.admin.authentication.service.AdminAuthService;
import com.flatsync.admin.authentication.service.AdminJwtService;
import com.flatsync.admin.authentication.validator.AdminAuthValidator;
import com.flatsync.admin.management.entity.AdminInvitation;
import com.flatsync.admin.management.repository.AdminInvitationRepository;
import com.flatsync.authentication.exception.AccountLockedException;
import com.flatsync.authentication.validator.OtpRateLimiter;
import com.flatsync.exception.BadRequestException;
import com.flatsync.exception.ForbiddenException;
import com.flatsync.exception.ResourceNotFoundException;
import com.flatsync.exception.UnauthorizedException;
import com.flatsync.integration.email.service.EmailService;
import com.flatsync.integration.otp.enums.OtpPurpose;
import com.flatsync.integration.otp.responsedtos.GeneratedOtpDTO;
import com.flatsync.integration.otp.service.OtpService;
import com.flatsync.user.entity.User;
import com.flatsync.user.enums.AccountStatus;
import com.flatsync.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminAuthServiceImpl implements AdminAuthService {

    private final UserRepository userRepository;
    private final AdminSessionRepository sessionRepository;
    private final AdminRefreshTokenRepository refreshTokenRepository;
    private final AdminPasswordResetTokenRepository resetTokenRepository;
    private final AdminInvitationRepository invitationRepository;
    private final PasswordEncoder passwordEncoder;
    private final OtpService otpService;
    private final OtpRateLimiter otpRateLimiter;
    private final EmailService emailService;
    private final AdminJwtService adminJwtService;
    private final AdminAuthValidator validator;
    private final AdminAuditService auditService;

    @Value("${app.security.login.max-failed-attempts:5}")
    private int maxFailedAttempts;

    @Value("${app.security.login.lock-duration-minutes:15}")
    private long lockDurationMinutes;

    @Value("${app.security.admin.session.inactivity-minutes:30}")
    private long sessionInactivityMinutes;

    @Value("${app.security.admin.session.max-lifetime-hours:12}")
    private long sessionMaxLifetimeHours;

    @Value("${app.security.password-reset.token-expiration-minutes:10}")
    private long resetTokenExpirationMinutes;

    @Override
    @Transactional(noRollbackFor = {UnauthorizedException.class, AccountLockedException.class, ForbiddenException.class})
    public AdminOtpChallengeDTO initiateLogin(AdminLoginRequestDTO request, String clientIp) {
        String email = validator.normalizeEmail(request.getEmail());
        otpRateLimiter.checkAndRecord("admin-login:" + email, clientIp);
        Instant now = Instant.now();

        User user = userRepository.findByEmailForUpdate(email).orElse(null);
        if (user == null || !user.getRole().isPlatformAdmin()) {
            auditService.record(null, "ADMIN_LOGIN_FAILED", "ADMIN_AUTH", null,
                    null, Map.of("reason", "unknown_or_non_admin"), "Invalid credentials", AuditOutcome.DENIED);
            throw new UnauthorizedException("INVALID_CREDENTIALS", AdminAuthConstants.GENERIC_INVALID_CREDENTIALS);
        }

        if (user.isAccountCurrentlyLocked(now)) {
            auditService.record(user.getId(), "ADMIN_LOGIN_LOCKED", "ADMIN", user.getId(),
                    null, null, "Account temporarily locked", AuditOutcome.DENIED);
            throw new AccountLockedException("Account temporarily locked due to repeated failed attempts. Try again later.");
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            int attempts = user.getFailedLoginAttempts() + 1;
            user.setFailedLoginAttempts(attempts);
            if (attempts >= maxFailedAttempts) {
                user.setLockedUntil(now.plus(Duration.ofMinutes(lockDurationMinutes)));
            }
            userRepository.save(user);
            auditService.record(user.getId(), "ADMIN_LOGIN_FAILED", "ADMIN", user.getId(),
                    null, Map.of("failedAttempts", attempts), "Password mismatch", AuditOutcome.FAILURE);
            throw new UnauthorizedException("INVALID_CREDENTIALS", AdminAuthConstants.GENERIC_INVALID_CREDENTIALS);
        }

        if (user.getAccountStatus() == AccountStatus.SUSPENDED) {
            auditService.record(user.getId(), "ADMIN_LOGIN_DENIED", "ADMIN", user.getId(),
                    null, null, "Account suspended", AuditOutcome.DENIED);
            throw new ForbiddenException("ACCOUNT_SUSPENDED", "Your administrator account is suspended.");
        }
        if (user.getAccountStatus() == AccountStatus.DEACTIVATED) {
            auditService.record(user.getId(), "ADMIN_LOGIN_DENIED", "ADMIN", user.getId(),
                    null, null, "Account deactivated", AuditOutcome.DENIED);
            throw new ForbiddenException("ACCOUNT_DEACTIVATED", "Your administrator account is deactivated.");
        }
        if (user.getAccountStatus() == AccountStatus.PENDING_ACTIVATION) {
            throw new ForbiddenException("PENDING_ACTIVATION", "Please complete your account activation using your invitation link first.");
        }

        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        userRepository.save(user);

        GeneratedOtpDTO otp = otpService.issueOtp(user, OtpPurpose.ADMIN_LOGIN_OTP, true);
        emailService.sendAdminLoginOtpEmail(user.getEmail(), user.getFullName(), otp.getPlainOtp(), otp.getExpirationMinutes());

        return AdminOtpChallengeDTO.builder()
                .email(user.getEmail())
                .otpRequired(true)
                .expiresAt(otp.getExpiresAt())
                .resendCooldownSeconds(otp.getResendCooldownSeconds())
                .message("We sent a verification code to your registered email.")
                .build();
    }

    @Override
    @Transactional
    public IssuedAdminAuth verifyLoginOtp(AdminVerifyOtpRequestDTO request) {
        String email = validator.normalizeEmail(request.getEmail());
        User admin = userRepository.findByEmailForUpdate(email)
                .filter(u -> u.getRole().isPlatformAdmin())
                .orElseThrow(() -> new BadRequestException("OTP_INVALID", AdminAuthConstants.GENERIC_OTP_INVALID));

        assertAdminEligible(admin);
        otpService.verifyAndConsume(admin, OtpPurpose.ADMIN_LOGIN_OTP, request.getOtp());

        Instant now = Instant.now();
        admin.setEmailVerified(true);
        admin.setLastLoginAt(now);
        admin.setFailedLoginAttempts(0);
        admin.setLockedUntil(null);
        userRepository.save(admin);

        IssuedAdminAuth issued = issueSessionBundle(admin, now);
        auditService.record(admin.getId(), "ADMIN_LOGIN_SUCCESS", "ADMIN", admin.getId(),
                null, Map.of("role", admin.getRole().name(), "mustChangePassword", admin.isMustChangePassword()),
                "Verified email OTP sign-in", AuditOutcome.SUCCESS);
        return issued;
    }

    @Override
    @Transactional
    public AdminOtpChallengeDTO resendLoginOtp(AdminEmailRequestDTO request, String clientIp) {
        String email = validator.normalizeEmail(request.getEmail());
        otpRateLimiter.checkAndRecord("admin-resend:" + email, clientIp);
        Instant fallback = Instant.now().plus(Duration.ofMinutes(otpService.getExpirationMinutes()));

        Optional<User> opt = userRepository.findByEmail(email)
                .filter(u -> u.getRole().isPlatformAdmin() && u.getAccountStatus() == AccountStatus.ACTIVE);
        if (opt.isPresent()) {
            User admin = opt.get();
            GeneratedOtpDTO otp = otpService.issueOtp(admin, OtpPurpose.ADMIN_LOGIN_OTP, true);
            emailService.sendAdminLoginOtpEmail(admin.getEmail(), admin.getFullName(), otp.getPlainOtp(), otp.getExpirationMinutes());
            return AdminOtpChallengeDTO.builder()
                    .email(email)
                    .otpRequired(true)
                    .expiresAt(otp.getExpiresAt())
                    .resendCooldownSeconds(otp.getResendCooldownSeconds())
                    .message(AdminAuthConstants.GENERIC_OTP_SENT)
                    .build();
        }
        return AdminOtpChallengeDTO.builder()
                .email(email)
                .otpRequired(true)
                .expiresAt(fallback)
                .resendCooldownSeconds(otpService.getResendCooldownSeconds())
                .message(AdminAuthConstants.GENERIC_OTP_SENT)
                .build();
    }

    @Override
    @Transactional(noRollbackFor = UnauthorizedException.class)
    public AdminAuthSessionResponseDTO restoreSession(String rawSessionToken) {
        if (rawSessionToken == null || rawSessionToken.isBlank()) {
            throw new UnauthorizedException("SESSION_MISSING", "No active administrator session.");
        }
        Instant now = Instant.now();
        AdminSession session = sessionRepository.findBySessionHashWithAdmin(validator.sha256(rawSessionToken))
                .orElseThrow(() -> new UnauthorizedException("SESSION_INVALID", "Administrator session expired or revoked."));

        if (!session.isActive(now)) {
            throw new UnauthorizedException("SESSION_EXPIRED", "Administrator session expired.");
        }
        Instant inactivityCutoff = session.getLastSeenAt().plus(Duration.ofMinutes(sessionInactivityMinutes));
        if (now.isAfter(inactivityCutoff)) {
            session.setRevokedAt(now);
            session.setRevocationReason("INACTIVITY_TIMEOUT");
            sessionRepository.save(session);
            throw new UnauthorizedException("SESSION_INACTIVE", "Administrator session timed out due to inactivity.");
        }

        User admin = session.getAdministrator();
        if (!admin.getRole().isPlatformAdmin() || admin.getAccountStatus() != AccountStatus.ACTIVE) {
            throw new UnauthorizedException("ACCOUNT_UNAVAILABLE", "Administrator account is no longer active.");
        }

        session.setLastSeenAt(now);
        sessionRepository.save(session);

        String accessToken = adminJwtService.generateAccessToken(admin, session);
        return AdminAuthSessionResponseDTO.builder()
                .accessToken(accessToken)
                .tokenType("Bearer")
                .expiresIn(adminJwtService.getAccessTokenExpirationSeconds())
                .mustChangePassword(admin.isMustChangePassword())
                .admin(toSummary(admin))
                .build();
    }

    @Override
    @Transactional(noRollbackFor = UnauthorizedException.class)
    public IssuedAdminAuth refresh(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw new UnauthorizedException("REFRESH_MISSING", "Missing administrator refresh token.");
        }
        Instant now = Instant.now();
        AdminRefreshToken existing = refreshTokenRepository.findByTokenHashWithAdmin(validator.sha256(rawRefreshToken))
                .orElseThrow(() -> new UnauthorizedException("REFRESH_INVALID", "Invalid refresh token."));

        AdminSession session = existing.getSession();
        User admin = existing.getAdministrator();
        if (existing.getRevokedAt() != null) {
            // Reuse detection: revoke the entire session immediately
            session.setRevokedAt(now);
            session.setRevocationReason("REFRESH_REUSE_DETECTED");
            sessionRepository.save(session);
            refreshTokenRepository.revokeAllForSession(session.getId(), now);
            throw new UnauthorizedException("REFRESH_REUSED", "Session revoked for security.");
        }
        if (existing.getExpiresAt().isBefore(now) || !session.isActive(now)
                || !admin.getRole().isPlatformAdmin() || admin.getAccountStatus() != AccountStatus.ACTIVE) {
            throw new UnauthorizedException("REFRESH_EXPIRED", "Refresh token expired.");
        }

        existing.setRevokedAt(now);
        refreshTokenRepository.save(existing);

        session.setLastSeenAt(now);
        sessionRepository.save(session);

        String newRawRefresh = validator.generateOpaqueToken();
        long refreshMaxAge = Duration.ofHours(sessionMaxLifetimeHours).getSeconds();
        refreshTokenRepository.save(AdminRefreshToken.builder()
                .administrator(admin)
                .session(session)
                .tokenHash(validator.sha256(newRawRefresh))
                .expiresAt(now.plusSeconds(refreshMaxAge))
                .build());

        String accessToken = adminJwtService.generateAccessToken(admin, session);
        return new IssuedAdminAuth(
                AdminAuthSessionResponseDTO.builder()
                        .accessToken(accessToken)
                        .tokenType("Bearer")
                        .expiresIn(adminJwtService.getAccessTokenExpirationSeconds())
                        .mustChangePassword(admin.isMustChangePassword())
                        .admin(toSummary(admin))
                        .build(),
                newRawRefresh,
                refreshMaxAge,
                null,
                0L
        );
    }

    @Override
    @Transactional
    public void logout(String rawSessionToken, String rawRefreshToken) {
        Instant now = Instant.now();
        if (rawSessionToken != null && !rawSessionToken.isBlank()) {
            sessionRepository.findBySessionHashWithAdmin(validator.sha256(rawSessionToken)).ifPresent(s -> {
                s.setRevokedAt(now);
                s.setRevocationReason("LOGOUT");
                sessionRepository.save(s);
                refreshTokenRepository.revokeAllForSession(s.getId(), now);
                auditService.record(s.getAdministrator().getId(), "ADMIN_LOGOUT", "ADMIN",
                        s.getAdministrator().getId(), null, null, "Administrator signed out", AuditOutcome.SUCCESS);
            });
        }
        if (rawRefreshToken != null && !rawRefreshToken.isBlank()) {
            refreshTokenRepository.findByTokenHashWithAdmin(validator.sha256(rawRefreshToken)).ifPresent(r -> {
                r.setRevokedAt(now);
                refreshTokenRepository.save(r);
            });
        }
    }

    @Override
    @Transactional(readOnly = true)
    public AdminInvitationPreviewDTO previewInvitation(String rawToken) {
        // Strictly read-only — email scanners opening the link MUST NOT consume the token
        if (rawToken == null || rawToken.isBlank()) {
            return AdminInvitationPreviewDTO.builder().valid(false).message("Invitation token is missing.").build();
        }
        Optional<AdminInvitation> opt = invitationRepository.findByTokenHashWithDetails(validator.sha256(rawToken.trim()));
        if (opt.isEmpty()) {
            return AdminInvitationPreviewDTO.builder().valid(false).message("This invitation link is invalid.").build();
        }
        AdminInvitation inv = opt.get();
        if (!"PENDING".equals(inv.getStatus())) {
            return AdminInvitationPreviewDTO.builder().valid(false).message("This invitation has already been used or revoked.").build();
        }
        if (inv.getExpiresAt().isBefore(Instant.now())) {
            return AdminInvitationPreviewDTO.builder().valid(false).message("This invitation link has expired.").build();
        }
        User admin = inv.getAdministrator();
        return AdminInvitationPreviewDTO.builder()
                .valid(true)
                .fullName(admin.getFullName())
                .emailMasked(maskEmail(admin.getEmail()))
                .expiresAt(inv.getExpiresAt())
                .build();
    }

    @Override
    @Transactional
    public AdminUserSummaryDTO activateAccount(AdminActivateRequestDTO request) {
        if (!request.getPassword().equals(request.getConfirmPassword())) {
            throw new BadRequestException("PASSWORD_MISMATCH", "Password and confirm password do not match.");
        }
        validator.validatePassword(request.getPassword());

        Instant now = Instant.now();
        AdminInvitation inv = invitationRepository.findByTokenHashWithDetails(validator.sha256(request.getToken().trim()))
                .orElseThrow(() -> new BadRequestException("INVITATION_INVALID", "This invitation link is invalid."));

        if (!"PENDING".equals(inv.getStatus())) {
            throw new BadRequestException("INVITATION_USED", "This invitation has already been used or revoked.");
        }
        if (inv.getExpiresAt().isBefore(now)) {
            inv.setStatus("EXPIRED");
            invitationRepository.save(inv);
            throw new BadRequestException("INVITATION_EXPIRED", "This invitation link has expired.");
        }

        User admin = userRepository.findByIdForUpdate(inv.getAdministrator().getId())
                .orElseThrow(() -> new ResourceNotFoundException("ADMIN_NOT_FOUND", "Administrator account not found."));
        if (admin.getAccountStatus() != AccountStatus.PENDING_ACTIVATION) {
            throw new BadRequestException("ALREADY_ACTIVATED", "This account is already activated.");
        }

        admin.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        admin.setPasswordChangedAt(now);
        admin.setEmailVerified(true);
        admin.setMustChangePassword(false);
        admin.setAccountStatus(AccountStatus.ACTIVE);
        userRepository.save(admin);

        inv.setStatus("CONSUMED");
        inv.setConsumedAt(now);
        invitationRepository.save(inv);

        auditService.record(admin.getId(), "ADMIN_ACCOUNT_ACTIVATED", "ADMIN", admin.getId(),
                Map.of("status", "PENDING_ACTIVATION"), Map.of("status", "ACTIVE"),
                "Administrator completed activation", AuditOutcome.SUCCESS);
        return toSummary(admin);
    }

    @Override
    @Transactional
    public void changeInitialPassword(UUID adminId, AdminChangeInitialPasswordRequestDTO request) {
        if (!request.getNewPassword().equals(request.getConfirmNewPassword())) {
            throw new BadRequestException("PASSWORD_MISMATCH", "New password and confirmation do not match.");
        }
        validator.validatePassword(request.getNewPassword());

        User admin = userRepository.findByIdForUpdate(adminId)
                .orElseThrow(() -> new ResourceNotFoundException("ADMIN_NOT_FOUND", "Administrator account not found."));
        if (!admin.getRole().isPlatformAdmin()) {
            throw new ForbiddenException("ADMIN_REQUIRED", "Administrator role required.");
        }
        if (!passwordEncoder.matches(request.getCurrentPassword(), admin.getPasswordHash())) {
            throw new BadRequestException("CURRENT_PASSWORD_INVALID", "Current password is incorrect.");
        }
        if (passwordEncoder.matches(request.getNewPassword(), admin.getPasswordHash())) {
            throw new BadRequestException("PASSWORD_REUSED", "New password must differ from the initial password.");
        }

        Instant now = Instant.now();
        admin.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        admin.setMustChangePassword(false);
        admin.setPasswordChangedAt(now);
        userRepository.save(admin);

        revokeAllSessionsForAdmin(admin.getId(), "INITIAL_PASSWORD_CHANGED");
        emailService.sendAdminPasswordChangedEmail(admin.getEmail(), admin.getFullName());
        auditService.record(admin.getId(), "ADMIN_INITIAL_PASSWORD_CHANGED", "ADMIN", admin.getId(),
                Map.of("mustChangePassword", true), Map.of("mustChangePassword", false),
                "Initial bootstrap password replaced", AuditOutcome.SUCCESS);
    }

    @Override
    @Transactional
    public AdminOtpChallengeDTO requestChangePasswordOtp(UUID adminId, String clientIp) {
        User admin = userRepository.findById(adminId)
                .orElseThrow(() -> new ResourceNotFoundException("ADMIN_NOT_FOUND", "Administrator account not found."));
        otpRateLimiter.checkAndRecord("admin-pwd-otp:" + admin.getEmail(), clientIp);
        GeneratedOtpDTO otp = otpService.issueOtp(admin, OtpPurpose.ADMIN_CHANGE_PASSWORD, true);
        emailService.sendAdminLoginOtpEmail(admin.getEmail(), admin.getFullName(), otp.getPlainOtp(), otp.getExpirationMinutes());
        return AdminOtpChallengeDTO.builder()
                .email(admin.getEmail())
                .otpRequired(true)
                .expiresAt(otp.getExpiresAt())
                .resendCooldownSeconds(otp.getResendCooldownSeconds())
                .message("Verification code sent to your email.")
                .build();
    }

    @Override
    @Transactional
    public void changePassword(UUID adminId, AdminChangePasswordRequestDTO request) {
        if (!request.getNewPassword().equals(request.getConfirmNewPassword())) {
            throw new BadRequestException("PASSWORD_MISMATCH", "New password and confirmation do not match.");
        }
        validator.validatePassword(request.getNewPassword());

        User admin = userRepository.findByIdForUpdate(adminId)
                .orElseThrow(() -> new ResourceNotFoundException("ADMIN_NOT_FOUND", "Administrator account not found."));
        if (!passwordEncoder.matches(request.getCurrentPassword(), admin.getPasswordHash())) {
            throw new BadRequestException("CURRENT_PASSWORD_INVALID", "Current password is incorrect.");
        }
        if (passwordEncoder.matches(request.getNewPassword(), admin.getPasswordHash())) {
            throw new BadRequestException("PASSWORD_REUSED", "New password must differ from your current password.");
        }

        otpService.verifyAndConsume(admin, OtpPurpose.ADMIN_CHANGE_PASSWORD, request.getOtp());

        Instant now = Instant.now();
        admin.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        admin.setMustChangePassword(false);
        admin.setPasswordChangedAt(now);
        userRepository.save(admin);

        revokeAllSessionsForAdmin(admin.getId(), "PASSWORD_CHANGED");
        emailService.sendAdminPasswordChangedEmail(admin.getEmail(), admin.getFullName());
        auditService.record(admin.getId(), "ADMIN_PASSWORD_CHANGED", "ADMIN", admin.getId(),
                null, null, "Password changed and all sessions revoked", AuditOutcome.SUCCESS);
    }

    @Override
    @Transactional
    public AdminOtpChallengeDTO forgotPassword(AdminEmailRequestDTO request, String clientIp) {
        String email = validator.normalizeEmail(request.getEmail());
        otpRateLimiter.checkAndRecord("admin-forgot:" + email, clientIp);
        Instant fallback = Instant.now().plus(Duration.ofMinutes(otpService.getExpirationMinutes()));

        Optional<User> opt = userRepository.findByEmail(email)
                .filter(u -> u.getRole().isPlatformAdmin() && u.getAccountStatus() == AccountStatus.ACTIVE);
        if (opt.isPresent()) {
            User admin = opt.get();
            GeneratedOtpDTO otp = otpService.issueOtp(admin, OtpPurpose.ADMIN_PASSWORD_RESET, true);
            emailService.sendAdminPasswordResetOtpEmail(admin.getEmail(), admin.getFullName(), otp.getPlainOtp(), otp.getExpirationMinutes());
            return AdminOtpChallengeDTO.builder()
                    .email(email)
                    .otpRequired(true)
                    .expiresAt(otp.getExpiresAt())
                    .resendCooldownSeconds(otp.getResendCooldownSeconds())
                    .message(AdminAuthConstants.GENERIC_OTP_SENT)
                    .build();
        }
        return AdminOtpChallengeDTO.builder()
                .email(email)
                .otpRequired(true)
                .expiresAt(fallback)
                .resendCooldownSeconds(otpService.getResendCooldownSeconds())
                .message(AdminAuthConstants.GENERIC_OTP_SENT)
                .build();
    }

    @Override
    @Transactional
    public Map<String, Object> verifyResetOtp(AdminVerifyOtpRequestDTO request) {
        String email = validator.normalizeEmail(request.getEmail());
        User admin = userRepository.findByEmailForUpdate(email)
                .filter(u -> u.getRole().isPlatformAdmin() && u.getAccountStatus() == AccountStatus.ACTIVE)
                .orElseThrow(() -> new BadRequestException("OTP_INVALID", AdminAuthConstants.GENERIC_OTP_INVALID));

        otpService.verifyAndConsume(admin, OtpPurpose.ADMIN_PASSWORD_RESET, request.getOtp());
        Instant now = Instant.now();
        resetTokenRepository.invalidateAllForAdmin(admin.getId(), now);

        String rawToken = validator.generateOpaqueToken();
        Instant expiresAt = now.plus(Duration.ofMinutes(resetTokenExpirationMinutes));
        resetTokenRepository.save(AdminPasswordResetToken.builder()
                .administrator(admin)
                .tokenHash(validator.sha256(rawToken))
                .expiresAt(expiresAt)
                .build());

        return Map.of("resetToken", rawToken, "expiresAt", expiresAt);
    }

    @Override
    @Transactional
    public void resetPassword(AdminResetPasswordRequestDTO request) {
        if (!request.getNewPassword().equals(request.getConfirmNewPassword())) {
            throw new BadRequestException("PASSWORD_MISMATCH", "New password and confirmation do not match.");
        }
        validator.validatePassword(request.getNewPassword());

        Instant now = Instant.now();
        AdminPasswordResetToken token = resetTokenRepository.findByTokenHashWithAdmin(validator.sha256(request.getResetToken()))
                .orElseThrow(() -> new BadRequestException("RESET_TOKEN_INVALID", "Password reset token is invalid or expired."));
        if (token.getConsumedAt() != null || token.getExpiresAt().isBefore(now)) {
            throw new BadRequestException("RESET_TOKEN_EXPIRED", "Password reset token has expired or already been used.");
        }

        User admin = userRepository.findByIdForUpdate(token.getAdministrator().getId())
                .orElseThrow(() -> new ResourceNotFoundException("ADMIN_NOT_FOUND", "Administrator account not found."));
        // Never allow suspended or deactivated accounts to regain access through password reset
        if (!admin.getRole().isPlatformAdmin() || admin.getAccountStatus() != AccountStatus.ACTIVE) {
            throw new ForbiddenException("ACCOUNT_UNAVAILABLE", "This administrator account cannot reset its password right now.");
        }

        token.setConsumedAt(now);
        resetTokenRepository.save(token);

        admin.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        admin.setMustChangePassword(false);
        admin.setPasswordChangedAt(now);
        admin.setFailedLoginAttempts(0);
        admin.setLockedUntil(null);
        userRepository.save(admin);

        revokeAllSessionsForAdmin(admin.getId(), "PASSWORD_RESET");
        emailService.sendAdminPasswordChangedEmail(admin.getEmail(), admin.getFullName());
        auditService.record(admin.getId(), "ADMIN_PASSWORD_RESET", "ADMIN", admin.getId(),
                null, null, "Password reset completed and sessions revoked", AuditOutcome.SUCCESS);
    }

    @Override
    @Transactional(readOnly = true)
    public AdminUserSummaryDTO getMe(UUID adminId) {
        User admin = userRepository.findById(adminId)
                .orElseThrow(() -> new ResourceNotFoundException("ADMIN_NOT_FOUND", "Administrator not found."));
        return toSummary(admin);
    }

    @Override
    @Transactional
    public AdminUserSummaryDTO updateMe(UUID adminId, AdminUpdateProfileRequestDTO request) {
        User admin = userRepository.findByIdForUpdate(adminId)
                .orElseThrow(() -> new ResourceNotFoundException("ADMIN_NOT_FOUND", "Administrator not found."));
        String oldName = admin.getFullName();
        String newName = validator.normalizeName(request.getFullName());
        admin.setFullName(newName);
        userRepository.save(admin);
        auditService.record(adminId, "ADMIN_PROFILE_UPDATED", "ADMIN", adminId,
                Map.of("fullName", oldName), Map.of("fullName", newName), "Updated own display name", AuditOutcome.SUCCESS);
        return toSummary(admin);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AdminSessionDTO> listMySessions(UUID adminId, UUID currentSessionId) {
        return sessionRepository.findActiveByAdminId(adminId, Instant.now()).stream()
                .map(s -> AdminSessionDTO.builder()
                        .id(s.getId())
                        .createdAt(s.getCreatedAt())
                        .lastSeenAt(s.getLastSeenAt())
                        .expiresAt(s.getExpiresAt())
                        .current(currentSessionId != null && currentSessionId.equals(s.getId()))
                        .build())
                .toList();
    }

    @Override
    @Transactional
    public void revokeSession(UUID adminId, UUID sessionId) {
        AdminSession s = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("SESSION_NOT_FOUND", "Session not found."));
        if (!s.getAdministrator().getId().equals(adminId)) {
            throw new ForbiddenException("FORBIDDEN", "Cannot revoke another administrator's session.");
        }
        Instant now = Instant.now();
        s.setRevokedAt(now);
        s.setRevocationReason("MANUAL_REVOKE");
        sessionRepository.save(s);
        refreshTokenRepository.revokeAllForSession(s.getId(), now);
    }

    @Override
    @Transactional
    public void revokeOtherSessions(UUID adminId, UUID currentSessionId) {
        if (currentSessionId == null) {
            revokeAllSessionsForAdmin(adminId, "REVOKE_OTHERS");
            return;
        }
        Instant now = Instant.now();
        sessionRepository.revokeOthersForAdmin(adminId, currentSessionId, now, "REVOKED_OTHER_SESSIONS");
    }

    @Override
    @Transactional
    public void revokeAllSessionsForAdmin(UUID adminId, String reason) {
        Instant now = Instant.now();
        sessionRepository.revokeAllForAdmin(adminId, now, reason);
        refreshTokenRepository.revokeAllForAdmin(adminId, now);
    }

    private IssuedAdminAuth issueSessionBundle(User admin, Instant now) {
        String rawSession = validator.generateOpaqueToken();
        String rawRefresh = validator.generateOpaqueToken();
        long maxAgeSeconds = Duration.ofHours(sessionMaxLifetimeHours).getSeconds();

        AdminSession session = sessionRepository.saveAndFlush(AdminSession.builder()
                .administrator(admin)
                .sessionHash(validator.sha256(rawSession))
                .tokenVersion(1L)
                .lastSeenAt(now)
                .expiresAt(now.plusSeconds(maxAgeSeconds))
                .build());

        refreshTokenRepository.save(AdminRefreshToken.builder()
                .administrator(admin)
                .session(session)
                .tokenHash(validator.sha256(rawRefresh))
                .expiresAt(now.plusSeconds(maxAgeSeconds))
                .build());

        String accessToken = adminJwtService.generateAccessToken(admin, session);
        return new IssuedAdminAuth(
                AdminAuthSessionResponseDTO.builder()
                        .accessToken(accessToken)
                        .tokenType("Bearer")
                        .expiresIn(adminJwtService.getAccessTokenExpirationSeconds())
                        .mustChangePassword(admin.isMustChangePassword())
                        .admin(toSummary(admin))
                        .build(),
                rawRefresh,
                maxAgeSeconds,
                rawSession,
                maxAgeSeconds
        );
    }

    private void assertAdminEligible(User admin) {
        if (admin.getAccountStatus() == AccountStatus.SUSPENDED) {
            throw new ForbiddenException("ACCOUNT_SUSPENDED", "Your administrator account is suspended.");
        }
        if (admin.getAccountStatus() == AccountStatus.DEACTIVATED) {
            throw new ForbiddenException("ACCOUNT_DEACTIVATED", "Your administrator account is deactivated.");
        }
        if (admin.getAccountStatus() != AccountStatus.ACTIVE) {
            throw new ForbiddenException("ACCOUNT_UNAVAILABLE", "Administrator account is not active.");
        }
    }

    private AdminUserSummaryDTO toSummary(User u) {
        return AdminUserSummaryDTO.builder()
                .id(u.getId())
                .fullName(u.getFullName())
                .email(u.getEmail())
                .role(u.getRole())
                .accountStatus(u.getAccountStatus())
                .emailVerified(u.isEmailVerified())
                .mustChangePassword(u.isMustChangePassword())
                .passwordChangedAt(u.getPasswordChangedAt())
                .lastLoginAt(u.getLastLoginAt())
                .createdAt(u.getCreatedAt())
                .build();
    }

    private String maskEmail(String email) {
        if (email == null) return "";
        int at = email.indexOf('@');
        if (at <= 1) return "***";
        return email.charAt(0) + "***" + email.substring(at);
    }
}
