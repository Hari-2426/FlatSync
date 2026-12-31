package com.flatsync.authentication;

import com.flatsync.activity.service.ActivityService;
import com.flatsync.authentication.entity.PasswordResetToken;
import com.flatsync.authentication.entity.RefreshToken;
import com.flatsync.authentication.exception.AccountLockedException;
import com.flatsync.authentication.exception.ConflictException;
import com.flatsync.authentication.mapper.AuthMapper;
import com.flatsync.authentication.repository.PasswordResetTokenRepository;
import com.flatsync.authentication.repository.RefreshTokenRepository;
import com.flatsync.authentication.requestdtos.ChangePasswordRequestDTO;
import com.flatsync.authentication.requestdtos.ForgotPasswordRequestDTO;
import com.flatsync.authentication.requestdtos.LoginRequestDTO;
import com.flatsync.authentication.requestdtos.ResetPasswordRequestDTO;
import com.flatsync.authentication.requestdtos.SignUpRequestDTO;
import com.flatsync.authentication.requestdtos.VerifyOtpRequestDTO;
import com.flatsync.authentication.requestdtos.VerifyResetOtpRequestDTO;
import com.flatsync.authentication.responsedtos.LoginResponseDTO;
import com.flatsync.authentication.responsedtos.SignUpResponseDTO;
import com.flatsync.authentication.responsedtos.VerifyResetOtpResponseDTO;
import com.flatsync.authentication.service.AuthSessionService;
import com.flatsync.authentication.service.AuthenticationService;
import com.flatsync.authentication.serviceimpl.AuthenticationServiceImpl;
import com.flatsync.authentication.serviceimpl.RefreshTokenServiceImpl;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthenticationServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private PasswordResetTokenRepository passwordResetTokenRepository;
    @Mock private RefreshTokenRepository refreshTokenRepository;
    @Mock private AuthSessionService authSessionService;
    @Mock private OtpService otpService;
    @Mock private EmailService emailService;
    @Mock private JwtService jwtService;
    @Mock private AuthMapper authMapper;
    @Mock private ActivityService activityService;

    private PasswordEncoder passwordEncoder;
    private RefreshTokenServiceImpl refreshTokenService;
    private AuthenticationServiceImpl authenticationService;
    private OtpRateLimiter otpRateLimiter;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder(4);
        refreshTokenService = new RefreshTokenServiceImpl(refreshTokenRepository, authSessionService);
        ReflectionTestUtils.setField(refreshTokenService, "refreshExpirationDays", 7L);

        otpRateLimiter = new OtpRateLimiter();
        ReflectionTestUtils.setField(otpRateLimiter, "maxPerEmailPerHour", 10);
        ReflectionTestUtils.setField(otpRateLimiter, "maxPerIpPerHour", 20);

        authenticationService = new AuthenticationServiceImpl(
                userRepository,
                passwordResetTokenRepository,
                passwordEncoder,
                otpService,
                emailService,
                jwtService,
                refreshTokenService,
                authSessionService,
                authMapper,
                new AuthValidator(),
                otpRateLimiter,
                new ChangePasswordRateLimiter(),
                activityService
        );
        ReflectionTestUtils.setField(authenticationService, "maxFailedAttempts", 5);
        ReflectionTestUtils.setField(authenticationService, "lockDurationMinutes", 15L);
        ReflectionTestUtils.setField(authenticationService, "resetTokenExpirationMinutes", 10L);
    }

    private User buildUser(AccountStatus status, boolean verified, String rawPassword) {
        User u = User.builder()
                .fullName("Meera Nair")
                .email("meera@flatsync.in")
                .passwordHash(passwordEncoder.encode(rawPassword))
                .role(Role.USER)
                .accountStatus(status)
                .emailVerified(verified)
                .failedLoginAttempts(0)
                .build();
        u.setId(UUID.randomUUID());
        return u;
    }

    @Test
    void signUp_createsPendingUserWithUserRoleAndDoesNotReturnOtp() {
        when(userRepository.findByEmailForUpdate("meera@flatsync.in")).thenReturn(Optional.empty());
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(UUID.randomUUID());
            return u;
        });
        when(otpService.issueOtp(any(User.class), eq(OtpPurpose.EMAIL_VERIFICATION), eq(false)))
                .thenReturn(GeneratedOtpDTO.builder()
                        .plainOtp("482910")
                        .expiresAt(Instant.now().plusSeconds(300))
                        .expirationMinutes(5)
                        .resendCooldownSeconds(60)
                        .build());

        SignUpResponseDTO res = authenticationService.signUp(
                SignUpRequestDTO.builder()
                        .fullName("  Meera   Nair ")
                        .email("  MEERA@FlatSync.IN  ")
                        .password("StrongPass1234")
                        .build(),
                "127.0.0.1"
        );

        assertThat(res.getEmail()).isEqualTo("meera@flatsync.in");
        assertThat(res.getExpirationMinutes()).isEqualTo(5);
        verify(emailService).sendVerificationOtpEmail(
                "meera@flatsync.in", "Meera Nair", "482910", 5);
    }

    @Test
    void signUp_rejectsDuplicateVerifiedEmail() {
        User existing = buildUser(AccountStatus.ACTIVE, true, "StrongPass1234");
        when(userRepository.findByEmailForUpdate("meera@flatsync.in")).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> authenticationService.signUp(
                SignUpRequestDTO.builder()
                        .fullName("Meera Nair")
                        .email("meera@flatsync.in")
                        .password("StrongPass1234")
                        .build(),
                "127.0.0.1"
        )).isInstanceOf(ConflictException.class);
    }

    @Test
    void verifyEmailOtp_activatesUserAndSendsWelcomeEmail() {
        User pending = buildUser(AccountStatus.PENDING_VERIFICATION, false, "StrongPass1234");
        when(userRepository.findByEmailForUpdate("meera@flatsync.in")).thenReturn(Optional.of(pending));

        authenticationService.verifyEmailOtp(
                VerifyOtpRequestDTO.builder().email("meera@flatsync.in").otp("123456").build()
        );

        assertThat(pending.isEmailVerified()).isTrue();
        assertThat(pending.getAccountStatus()).isEqualTo(AccountStatus.ACTIVE);
        verify(otpService).verifyAndConsume(pending, OtpPurpose.EMAIL_VERIFICATION, "123456");
        verify(emailService).sendWelcomeEmail("meera@flatsync.in", "Meera Nair");
    }

    @Test
    void login_rejectsUnverifiedAccount() {
        User pending = buildUser(AccountStatus.PENDING_VERIFICATION, false, "StrongPass1234");
        when(userRepository.findByEmailForUpdate("meera@flatsync.in")).thenReturn(Optional.of(pending));

        assertThatThrownBy(() -> authenticationService.login(
                LoginRequestDTO.builder().email("meera@flatsync.in").password("StrongPass1234").build()
        )).isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("verify your email");
    }

    @Test
    void login_rejectsSuspendedAccount() {
        User suspended = buildUser(AccountStatus.SUSPENDED, true, "StrongPass1234");
        when(userRepository.findByEmailForUpdate("meera@flatsync.in")).thenReturn(Optional.of(suspended));

        assertThatThrownBy(() -> authenticationService.login(
                LoginRequestDTO.builder().email("meera@flatsync.in").password("StrongPass1234").build()
        )).isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("suspended");
    }

    @Test
    void login_succeedsAndResetsFailedAttempts() {
        User active = buildUser(AccountStatus.ACTIVE, true, "StrongPass1234");
        active.setFailedLoginAttempts(3);

        when(userRepository.findByEmailForUpdate("meera@flatsync.in")).thenReturn(Optional.of(active));
        when(jwtService.generateAccessToken(active)).thenReturn("signed-jwt");
        when(jwtService.getAccessTokenExpirationSeconds()).thenReturn(900L);
        when(refreshTokenRepository.save(any(RefreshToken.class))).thenAnswer(inv -> inv.getArgument(0));
        when(authSessionService.createSession(active))
                .thenReturn(new AuthSessionService.IssuedSession("session-opaque", 604800L));
        when(authMapper.toUserSummary(active)).thenReturn(
                LoginResponseDTO.AuthUserSummaryDTO.builder()
                        .id(active.getId())
                        .fullName(active.getFullName())
                        .email(active.getEmail())
                        .role(Role.USER)
                        .build()
        );

        AuthenticationService.AuthSessionResult result = authenticationService.login(
                LoginRequestDTO.builder().email("meera@flatsync.in").password("StrongPass1234").build()
        );

        assertThat(active.getFailedLoginAttempts()).isZero();
        assertThat(active.getLastLoginAt()).isNotNull();
        assertThat(result.response().getAccessToken()).isEqualTo("signed-jwt");
        assertThat(result.rawRefreshToken()).isNotBlank();
    }

    @Test
    void login_locksAccountAfterFifthWrongPassword() {
        User active = buildUser(AccountStatus.ACTIVE, true, "StrongPass1234");
        active.setFailedLoginAttempts(4);
        when(userRepository.findByEmailForUpdate("meera@flatsync.in")).thenReturn(Optional.of(active));

        assertThatThrownBy(() -> authenticationService.login(
                LoginRequestDTO.builder().email("meera@flatsync.in").password("WrongPass1234").build()
        )).isInstanceOf(AccountLockedException.class);
        assertThat(active.getLockedUntil()).isAfter(Instant.now());
    }

    @Test
    void refreshToken_detectsRevokedTokenReuseAndRevokesAllSessions() {
        User active = buildUser(AccountStatus.ACTIVE, true, "StrongPass1234");
        RefreshToken revoked = RefreshToken.builder()
                .user(active)
                .tokenHash(RefreshTokenServiceImpl.sha256Hex("stolen-token"))
                .expiresAt(Instant.now().plusSeconds(3600))
                .revokedAt(Instant.now().minusSeconds(60))
                .build();

        when(refreshTokenRepository.findByTokenHashForUpdate(revoked.getTokenHash()))
                .thenReturn(Optional.of(revoked));

        assertThatThrownBy(() -> refreshTokenService.rotateRefreshToken("stolen-token"))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessageContaining("revoked");
        verify(refreshTokenRepository).revokeAllActiveByUserId(eq(active.getId()), any());
        verify(authSessionService).revokeAllForUser(active);
    }

    @Test
    void forgotPassword_doesNotRevealUnregisteredEmail() {
        when(userRepository.findByEmail("ghost@flatsync.in")).thenReturn(Optional.empty());
        when(otpService.getExpirationMinutes()).thenReturn(5);
        when(otpService.getResendCooldownSeconds()).thenReturn(60);

        var res = authenticationService.forgotPassword(
                ForgotPasswordRequestDTO.builder().email("ghost@flatsync.in").build(), "127.0.0.1");

        assertThat(res.getEmail()).isEqualTo("ghost@flatsync.in");
        verifyNoInteractions(emailService);
    }

    @Test
    void verifyResetOtp_andResetPassword_revokesSessionsAndRejectsOldPassword() {
        User active = buildUser(AccountStatus.ACTIVE, true, "OldPassword123");
        when(userRepository.findByEmailForUpdate("meera@flatsync.in")).thenReturn(Optional.of(active));
        when(passwordResetTokenRepository.save(any(PasswordResetToken.class))).thenAnswer(inv -> inv.getArgument(0));

        VerifyResetOtpResponseDTO resetOtpRes = authenticationService.verifyResetOtp(
                VerifyResetOtpRequestDTO.builder().email("meera@flatsync.in").otp("654321").build()
        );
        assertThat(resetOtpRes.getResetToken()).isNotBlank();

        PasswordResetToken stored = PasswordResetToken.builder()
                .user(active)
                .tokenHash(RefreshTokenServiceImpl.sha256Hex(resetOtpRes.getResetToken()))
                .expiresAt(Instant.now().plusSeconds(600))
                .build();
        when(passwordResetTokenRepository.findByTokenHashForUpdate(stored.getTokenHash()))
                .thenReturn(Optional.of(stored));

        authenticationService.resetPassword(
                ResetPasswordRequestDTO.builder()
                        .resetToken(resetOtpRes.getResetToken())
                        .newPassword("NewPassword456")
                        .build()
        );

        assertThat(passwordEncoder.matches("NewPassword456", active.getPasswordHash())).isTrue();
        assertThat(passwordEncoder.matches("OldPassword123", active.getPasswordHash())).isFalse();
        assertThat(stored.getConsumedAt()).isNotNull();
        verify(refreshTokenRepository).revokeAllActiveByUserId(eq(active.getId()), any());
        verify(authSessionService).revokeAllForUser(active);
        verify(emailService).sendPasswordChangedEmail("meera@flatsync.in", "Meera Nair");
    }

    @Test
    void logout_revokesCurrentRefreshToken() {
        User active = buildUser(AccountStatus.ACTIVE, true, "StrongPass1234");
        RefreshToken token = RefreshToken.builder()
                .user(active)
                .tokenHash(RefreshTokenServiceImpl.sha256Hex("valid-refresh"))
                .expiresAt(Instant.now().plusSeconds(3600))
                .build();
        when(refreshTokenRepository.findByTokenHashForUpdate(token.getTokenHash()))
                .thenReturn(Optional.of(token));

        var res = authenticationService.logout("valid-refresh", "session-token");

        assertThat(res.isLoggedOut()).isTrue();
        assertThat(token.getRevokedAt()).isNotNull();
        verify(authSessionService).revokeByRawToken("session-token");
    }

    @Test
    void changePassword_succeedsRevokesSessionsAndDoesNotRollbackOnMailFailure() {
        User active = buildUser(AccountStatus.ACTIVE, true, "CurrentPass123");
        when(userRepository.findById(active.getId())).thenReturn(Optional.of(active));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        doThrow(new RuntimeException("SMTP unavailable"))
                .when(emailService).sendPasswordChangedEmail(active.getEmail(), active.getFullName());

        var res = authenticationService.changePassword(
                active.getId(),
                ChangePasswordRequestDTO.builder()
                        .currentPassword("CurrentPass123")
                        .newPassword("BrandNewPass456")
                        .build(),
                "127.0.0.1"
        );

        assertThat(res.isChanged()).isTrue();
        assertThat(passwordEncoder.matches("BrandNewPass456", active.getPasswordHash())).isTrue();
        assertThat(passwordEncoder.matches("CurrentPass123", active.getPasswordHash())).isFalse();
        verify(refreshTokenRepository).revokeAllActiveByUserId(eq(active.getId()), any());
        verify(authSessionService).revokeAllForUser(active);
    }

    @Test
    void changePassword_rejectsWrongCurrentPasswordAndSamePassword() {
        User active = buildUser(AccountStatus.ACTIVE, true, "CurrentPass123");
        when(userRepository.findById(active.getId())).thenReturn(Optional.of(active));

        assertThatThrownBy(() -> authenticationService.changePassword(
                active.getId(),
                ChangePasswordRequestDTO.builder()
                        .currentPassword("WrongPass123")
                        .newPassword("BrandNewPass456")
                        .build(),
                "127.0.0.1"
        )).isInstanceOf(BadRequestException.class);

        assertThatThrownBy(() -> authenticationService.changePassword(
                active.getId(),
                ChangePasswordRequestDTO.builder()
                        .currentPassword("CurrentPass123")
                        .newPassword("CurrentPass123")
                        .build(),
                "127.0.0.1"
        )).isInstanceOf(BadRequestException.class);
    }
}
