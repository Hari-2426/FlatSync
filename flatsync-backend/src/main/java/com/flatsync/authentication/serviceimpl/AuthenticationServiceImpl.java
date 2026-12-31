package com.flatsync.authentication.serviceimpl;

import com.flatsync.authentication.constants.AuthConstants;
import com.flatsync.activity.enums.ActivityType;
import com.flatsync.activity.service.ActivityService;
import com.flatsync.authentication.entity.PasswordResetToken;
import com.flatsync.authentication.exception.AccountLockedException;
import com.flatsync.authentication.exception.ConflictException;
import com.flatsync.authentication.mapper.AuthMapper;
import com.flatsync.authentication.repository.PasswordResetTokenRepository;
import com.flatsync.authentication.requestdtos.ChangePasswordRequestDTO;
import com.flatsync.authentication.requestdtos.ForgotPasswordRequestDTO;
import com.flatsync.authentication.requestdtos.LoginRequestDTO;
import com.flatsync.authentication.requestdtos.ResendOtpRequestDTO;
import com.flatsync.authentication.requestdtos.ResetPasswordRequestDTO;
import com.flatsync.authentication.requestdtos.SignUpRequestDTO;
import com.flatsync.authentication.requestdtos.VerifyOtpRequestDTO;
import com.flatsync.authentication.requestdtos.VerifyResetOtpRequestDTO;
import com.flatsync.authentication.responsedtos.ChangePasswordResponseDTO;
import com.flatsync.authentication.responsedtos.ForgotPasswordResponseDTO;
import com.flatsync.authentication.responsedtos.LoginResponseDTO;
import com.flatsync.authentication.responsedtos.LogoutResponseDTO;
import com.flatsync.authentication.responsedtos.RefreshTokenResponseDTO;
import com.flatsync.authentication.responsedtos.ResendOtpResponseDTO;
import com.flatsync.authentication.responsedtos.ResetPasswordResponseDTO;
import com.flatsync.authentication.responsedtos.SignUpResponseDTO;
import com.flatsync.authentication.responsedtos.VerifyOtpResponseDTO;
import com.flatsync.authentication.responsedtos.VerifyResetOtpResponseDTO;
import com.flatsync.authentication.service.AuthSessionService;
import com.flatsync.authentication.service.AuthenticationService;
import com.flatsync.authentication.service.RefreshTokenService;
import com.flatsync.authentication.validator.AuthValidator;
import com.flatsync.authentication.validator.ChangePasswordRateLimiter;
import com.flatsync.authentication.validator.OtpRateLimiter;
import com.flatsync.exception.BadRequestException;
import com.flatsync.exception.ForbiddenException;
import com.flatsync.exception.UnauthorizedException;
import com.flatsync.integration.email.service.EmailService;
import com.flatsync.integration.otp.enums.OtpPurpose;
import com.flatsync.integration.otp.responsedtos.GeneratedOtpDTO;
import com.flatsync.integration.otp.service.OtpService;
import com.flatsync.security.service.JwtService;
import com.flatsync.user.entity.User;
import com.flatsync.user.enums.AccountStatus;
import com.flatsync.user.enums.Role;
import com.flatsync.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthenticationServiceImpl implements AuthenticationService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final OtpService otpService;
    private final EmailService emailService;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final AuthSessionService authSessionService;
    private final AuthMapper authMapper;
    private final AuthValidator authValidator;
    private final OtpRateLimiter otpRateLimiter;
    private final ChangePasswordRateLimiter changePasswordRateLimiter;
    private final ActivityService activityService;

    @Value("${app.security.login.max-failed-attempts:5}")
    private int maxFailedAttempts;

    @Value("${app.security.login.lock-duration-minutes:15}")
    private long lockDurationMinutes;

    @Value("${app.security.password-reset.token-expiration-minutes:10}")
    private long resetTokenExpirationMinutes;

    @Override
    @Transactional
    public SignUpResponseDTO signUp(SignUpRequestDTO request, String clientIp) {
        String email = authValidator.normalizeEmail(request.getEmail());
        String fullName = authValidator.normalizeName(request.getFullName());

        otpRateLimiter.checkAndRecord(email, clientIp);

        Optional<User> existingOpt = userRepository.findByEmailForUpdate(email);
        User user;

        if (existingOpt.isPresent()) {
            User existing = existingOpt.get();
            if (existing.isEmailVerified() || existing.getAccountStatus() == AccountStatus.ACTIVE) {
                throw new ConflictException(
                        "EMAIL_ALREADY_EXISTS",
                        "An account with this email address already exists. Please sign in instead."
                );
            }
            if (existing.getAccountStatus() == AccountStatus.SUSPENDED
                    || existing.getAccountStatus() == AccountStatus.DEACTIVATED) {
                throw new ForbiddenException(
                        "ACCOUNT_UNAVAILABLE",
                        "This email address cannot be used to register right now."
                );
            }
            // Safe handling of existing unverified account: refresh details & re-issue OTP
            existing.setFullName(fullName);
            existing.setPasswordHash(passwordEncoder.encode(request.getPassword()));
            user = userRepository.save(existing);
        } else {
            user = User.builder()
                    .fullName(fullName)
                    .email(email)
                    .passwordHash(passwordEncoder.encode(request.getPassword()))
                    .role(Role.USER) // Never accept ADMIN from public registration
                    .accountStatus(AccountStatus.PENDING_VERIFICATION)
                    .emailVerified(false)
                    .failedLoginAttempts(0)
                    .build();
            user = userRepository.save(user);
        }

        GeneratedOtpDTO otp = otpService.issueOtp(user, OtpPurpose.EMAIL_VERIFICATION, false);
        emailService.sendVerificationOtpEmail(
                user.getEmail(), user.getFullName(), otp.getPlainOtp(), otp.getExpirationMinutes());

        log.info("Registered userId={} pending email verification", user.getId());

        return SignUpResponseDTO.builder()
                .email(user.getEmail())
                .expiresAt(otp.getExpiresAt())
                .expirationMinutes(otp.getExpirationMinutes())
                .resendCooldownSeconds(otp.getResendCooldownSeconds())
                .build();
    }

    @Override
    @Transactional
    public VerifyOtpResponseDTO verifyEmailOtp(VerifyOtpRequestDTO request) {
        String email = authValidator.normalizeEmail(request.getEmail());
        User user = userRepository.findByEmailForUpdate(email)
                .orElseThrow(() -> new BadRequestException("OTP_INVALID",
                        "The verification code is incorrect. Please try again."));

        if (user.isEmailVerified() && user.getAccountStatus() == AccountStatus.ACTIVE) {
            return VerifyOtpResponseDTO.builder()
                    .verified(true)
                    .email(user.getEmail())
                    .build();
        }

        otpService.verifyAndConsume(user, OtpPurpose.EMAIL_VERIFICATION, request.getOtp());

        user.setEmailVerified(true);
        user.setAccountStatus(AccountStatus.ACTIVE);
        userRepository.save(user);

        emailService.sendWelcomeEmail(user.getEmail(), user.getFullName());
        activityService.recordActivity(user.getId(), ActivityType.EMAIL_VERIFIED, user.getId(), "USER");
        log.info("Email verified and account activated for userId={}", user.getId());

        return VerifyOtpResponseDTO.builder()
                .verified(true)
                .email(user.getEmail())
                .build();
    }

    @Override
    @Transactional
    public ResendOtpResponseDTO resendOtp(ResendOtpRequestDTO request, String clientIp) {
        String email = authValidator.normalizeEmail(request.getEmail());
        otpRateLimiter.checkAndRecord(email, clientIp);

        Instant fallbackExpiry = Instant.now().plus(Duration.ofMinutes(otpService.getExpirationMinutes()));
        Optional<User> userOpt = userRepository.findByEmail(email);

        if (userOpt.isEmpty()) {
            return ResendOtpResponseDTO.builder()
                    .email(email)
                    .expiresAt(fallbackExpiry)
                    .resendCooldownSeconds(otpService.getResendCooldownSeconds())
                    .build();
        }

        User user = userOpt.get();
        if (user.getRole().isPlatformAdmin()) {
            return ResendOtpResponseDTO.builder()
                    .email(email)
                    .expiresAt(fallbackExpiry)
                    .resendCooldownSeconds(otpService.getResendCooldownSeconds())
                    .build();
        }
        if (request.getPurpose() == OtpPurpose.EMAIL_VERIFICATION && user.isEmailVerified()) {
            return ResendOtpResponseDTO.builder()
                    .email(email)
                    .expiresAt(fallbackExpiry)
                    .resendCooldownSeconds(otpService.getResendCooldownSeconds())
                    .build();
        }

        if (request.getPurpose() == OtpPurpose.PASSWORD_RESET
                && (user.getAccountStatus() == AccountStatus.SUSPENDED
                || user.getAccountStatus() == AccountStatus.DEACTIVATED)) {
            return ResendOtpResponseDTO.builder()
                    .email(email)
                    .expiresAt(fallbackExpiry)
                    .resendCooldownSeconds(otpService.getResendCooldownSeconds())
                    .build();
        }

        GeneratedOtpDTO otp = otpService.issueOtp(user, request.getPurpose(), true);
        if (request.getPurpose() == OtpPurpose.EMAIL_VERIFICATION) {
            emailService.sendVerificationOtpEmail(
                    user.getEmail(), user.getFullName(), otp.getPlainOtp(), otp.getExpirationMinutes());
        } else {
            emailService.sendPasswordResetOtpEmail(
                    user.getEmail(), user.getFullName(), otp.getPlainOtp(), otp.getExpirationMinutes());
        }

        return ResendOtpResponseDTO.builder()
                .email(user.getEmail())
                .expiresAt(otp.getExpiresAt())
                .resendCooldownSeconds(otp.getResendCooldownSeconds())
                .build();
    }

    @Override
    @Transactional(noRollbackFor = {UnauthorizedException.class, AccountLockedException.class, ForbiddenException.class})
    public AuthSessionResult login(LoginRequestDTO request) {
        String email = authValidator.normalizeEmail(request.getEmail());
        Instant now = Instant.now();

        User user = userRepository.findByEmailForUpdate(email)
                .orElseThrow(() -> new UnauthorizedException(
                        "INVALID_CREDENTIALS", AuthConstants.GENERIC_INVALID_CREDENTIALS));

        if (user.isAccountCurrentlyLocked(now)) {
            throw new AccountLockedException(
                    "Your account is temporarily locked due to multiple failed sign-in attempts. Please try again later.");
        }

        // Strict isolation: platform administrators cannot authenticate on the normal user login page.
        // Return the exact same generic error so role and admin portal existence are never disclosed.
        if (user.getRole().isPlatformAdmin()) {
            throw new UnauthorizedException("INVALID_CREDENTIALS", AuthConstants.GENERIC_INVALID_CREDENTIALS);
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            int nextAttempts = user.getFailedLoginAttempts() + 1;
            user.setFailedLoginAttempts(nextAttempts);
            if (nextAttempts >= maxFailedAttempts) {
                user.setLockedUntil(now.plus(Duration.ofMinutes(lockDurationMinutes)));
                userRepository.save(user);
                log.warn("Account locked temporarily for userId={} after {} failed attempts",
                        user.getId(), nextAttempts);
                throw new AccountLockedException(
                        "Too many failed attempts. Your account has been temporarily locked for "
                                + lockDurationMinutes + " minutes.");
            }
            userRepository.save(user);
            throw new UnauthorizedException("INVALID_CREDENTIALS", AuthConstants.GENERIC_INVALID_CREDENTIALS);
        }

        if (!user.isEmailVerified() || user.getAccountStatus() == AccountStatus.PENDING_VERIFICATION) {
            throw new ForbiddenException(
                    "EMAIL_NOT_VERIFIED",
                    "Please verify your email address before signing in."
            );
        }

        if (user.getAccountStatus() == AccountStatus.SUSPENDED) {
            throw new ForbiddenException(
                    "ACCOUNT_SUSPENDED",
                    "Your account has been suspended. Please contact support."
            );
        }

        if (user.getAccountStatus() == AccountStatus.DEACTIVATED) {
            throw new ForbiddenException(
                    "ACCOUNT_DEACTIVATED",
                    "Your account is deactivated."
            );
        }

        // Successful login: reset lock state & update lastLoginAt
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        user.setLastLoginAt(now);
        userRepository.save(user);

        String accessToken = jwtService.generateAccessToken(user);
        RefreshTokenService.IssuedRefreshToken refresh = refreshTokenService.createRefreshToken(user);
        AuthSessionService.IssuedSession session = authSessionService.createSession(user);

        LoginResponseDTO response = LoginResponseDTO.builder()
                .accessToken(accessToken)
                .tokenType("Bearer")
                .expiresIn(jwtService.getAccessTokenExpirationSeconds())
                .user(authMapper.toUserSummary(user))
                .build();

        log.info("User logged in successfully userId={}", user.getId());
        return new AuthSessionResult(
                response,
                refresh.rawToken(),
                refresh.maxAgeSeconds(),
                session.rawToken(),
                session.maxAgeSeconds()
        );
    }

    @Override
    @Transactional(noRollbackFor = UnauthorizedException.class)
    public RefreshTokenResponseDTO restoreSession(String rawSessionToken) {
        User user = authSessionService.validateAndTouchSession(rawSessionToken);
        String accessToken = jwtService.generateAccessToken(user);
        log.debug("Session restored without rotation for userId={}", user.getId());
        return RefreshTokenResponseDTO.builder()
                .accessToken(accessToken)
                .tokenType("Bearer")
                .expiresIn(jwtService.getAccessTokenExpirationSeconds())
                .user(authMapper.toUserSummary(user))
                .build();
    }

    @Override
    @Transactional(noRollbackFor = UnauthorizedException.class)
    public RefreshSessionResult refreshToken(String rawRefreshToken) {
        RefreshTokenService.RotatedRefreshToken rotated =
                refreshTokenService.rotateRefreshToken(rawRefreshToken);

        String accessToken = jwtService.generateAccessToken(rotated.user());
        RefreshTokenResponseDTO response = RefreshTokenResponseDTO.builder()
                .accessToken(accessToken)
                .tokenType("Bearer")
                .expiresIn(jwtService.getAccessTokenExpirationSeconds())
                .user(authMapper.toUserSummary(rotated.user()))
                .build();

        log.info("Refresh token rotated successfully for userId={}", rotated.user().getId());
        return new RefreshSessionResult(response, rotated.rawToken(), rotated.maxAgeSeconds());
    }

    @Override
    @Transactional
    public ForgotPasswordResponseDTO forgotPassword(ForgotPasswordRequestDTO request, String clientIp) {
        String email = authValidator.normalizeEmail(request.getEmail());
        otpRateLimiter.checkAndRecord(email, clientIp);

        Instant fallbackExpiry = Instant.now().plus(Duration.ofMinutes(otpService.getExpirationMinutes()));
        Optional<User> userOpt = userRepository.findByEmail(email);

        if (userOpt.isPresent()) {
            User user = userOpt.get();
            if (user.getRole() == Role.USER && user.isEmailVerified() && user.getAccountStatus() == AccountStatus.ACTIVE) {
                GeneratedOtpDTO otp = otpService.issueOtp(user, OtpPurpose.PASSWORD_RESET, false);
                emailService.sendPasswordResetOtpEmail(
                        user.getEmail(), user.getFullName(), otp.getPlainOtp(), otp.getExpirationMinutes());
                return ForgotPasswordResponseDTO.builder()
                        .email(email)
                        .expiresAt(otp.getExpiresAt())
                        .resendCooldownSeconds(otp.getResendCooldownSeconds())
                        .build();
            }
        }

        // Always return generic metadata so account existence is never leaked
        return ForgotPasswordResponseDTO.builder()
                .email(email)
                .expiresAt(fallbackExpiry)
                .resendCooldownSeconds(otpService.getResendCooldownSeconds())
                .build();
    }

    @Override
    @Transactional
    public VerifyResetOtpResponseDTO verifyResetOtp(VerifyResetOtpRequestDTO request) {
        String email = authValidator.normalizeEmail(request.getEmail());
        User user = userRepository.findByEmailForUpdate(email)
                .orElseThrow(() -> new BadRequestException("OTP_INVALID",
                        "The verification code is incorrect. Please try again."));

        otpService.verifyAndConsume(user, OtpPurpose.PASSWORD_RESET, request.getOtp());

        Instant now = Instant.now();
        passwordResetTokenRepository.consumeAllActiveByUserId(user.getId(), now);

        String rawResetToken = generateResetToken();
        Instant expiresAt = now.plus(Duration.ofMinutes(resetTokenExpirationMinutes));

        PasswordResetToken entity = PasswordResetToken.builder()
                .user(user)
                .tokenHash(RefreshTokenServiceImpl.sha256Hex(rawResetToken))
                .expiresAt(expiresAt)
                .build();
        passwordResetTokenRepository.save(entity);

        return VerifyResetOtpResponseDTO.builder()
                .verified(true)
                .email(user.getEmail())
                .resetToken(rawResetToken)
                .expiresAt(expiresAt)
                .build();
    }

    @Override
    @Transactional
    public ResetPasswordResponseDTO resetPassword(ResetPasswordRequestDTO request) {
        Instant now = Instant.now();
        String tokenHash = RefreshTokenServiceImpl.sha256Hex(request.getResetToken());

        PasswordResetToken token = passwordResetTokenRepository.findByTokenHashForUpdate(tokenHash)
                .orElseThrow(() -> new BadRequestException("RESET_TOKEN_INVALID",
                        "This reset session is invalid or has expired."));

        if (token.isConsumed() || token.isExpired(now)) {
            token.setConsumedAt(now);
            passwordResetTokenRepository.save(token);
            throw new BadRequestException("RESET_TOKEN_EXPIRED",
                    "This reset session has expired. Please request a new code.");
        }

        User user = token.getUser();
        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        userRepository.save(user);

        // Consume this token and any other outstanding reset tokens for the user
        token.setConsumedAt(now);
        passwordResetTokenRepository.save(token);
        passwordResetTokenRepository.consumeAllActiveByUserId(user.getId(), now);

        // Revoke all existing sessions & refresh tokens so old credentials cannot be reused
        refreshTokenService.revokeAllForUser(user);
        authSessionService.revokeAllForUser(user);

        emailService.sendPasswordChangedEmail(user.getEmail(), user.getFullName());
        activityService.recordActivity(user.getId(), ActivityType.PASSWORD_RESET, user.getId(), "USER");
        log.info("Password reset completed and active sessions revoked for userId={}", user.getId());

        return ResetPasswordResponseDTO.builder()
                .reset(true)
                .email(user.getEmail())
                .build();
    }

    @Override
    @Transactional(noRollbackFor = {BadRequestException.class, UnauthorizedException.class})
    public ChangePasswordResponseDTO changePassword(UUID userId, ChangePasswordRequestDTO request, String clientIp) {
        changePasswordRateLimiter.checkAndRecord(userId, clientIp);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UnauthorizedException("USER_NOT_FOUND", "Account not found."));

        if (user.getAccountStatus() != AccountStatus.ACTIVE || !user.isEmailVerified()) {
            throw new ForbiddenException("ACCOUNT_UNAVAILABLE", "Your account is not eligible for password changes right now.");
        }

        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPasswordHash())) {
            throw new BadRequestException("INVALID_CURRENT_PASSWORD", "Your current password is incorrect.");
        }

        if (passwordEncoder.matches(request.getNewPassword(), user.getPasswordHash())) {
            throw new BadRequestException("SAME_PASSWORD", "Your new password must be different from your current password.");
        }

        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        userRepository.save(user);

        // Revoke all refresh tokens and server-managed sessions so old credentials cannot be reused.
        // Note: any already-issued stateless JWT access token remains valid until its short expiry window (15m).
        refreshTokenService.revokeAllForUser(user);
        authSessionService.revokeAllForUser(user);

        try {
            emailService.sendPasswordChangedEmail(user.getEmail(), user.getFullName());
        } catch (Exception ex) {
            // Never roll back a successful password update solely because notification delivery failed
            log.warn("Password-changed notification email could not be sent for userId={}", user.getId());
        }

        activityService.recordActivity(user.getId(), ActivityType.PASSWORD_CHANGED, user.getId(), "USER");
        log.info("Password changed and active sessions revoked for userId={}", user.getId());
        return ChangePasswordResponseDTO.builder()
                .changed(true)
                .email(user.getEmail())
                .build();
    }

    @Override
    @Transactional
    public LogoutResponseDTO logout(String rawRefreshToken, String rawSessionToken) {
        refreshTokenService.revokeByRawToken(rawRefreshToken);
        authSessionService.revokeByRawToken(rawSessionToken);
        return LogoutResponseDTO.builder()
                .loggedOut(true)
                .build();
    }

    private String generateResetToken() {
        byte[] bytes = new byte[36];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
