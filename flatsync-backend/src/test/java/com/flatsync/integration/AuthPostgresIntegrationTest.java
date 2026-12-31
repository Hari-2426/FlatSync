package com.flatsync.integration;

import com.flatsync.authentication.requestdtos.LoginRequestDTO;
import com.flatsync.authentication.requestdtos.SignUpRequestDTO;
import com.flatsync.authentication.requestdtos.VerifyOtpRequestDTO;
import com.flatsync.authentication.service.AuthenticationService;
import com.flatsync.integration.email.service.EmailService;
import com.flatsync.user.entity.User;
import com.flatsync.user.enums.AccountStatus;
import com.flatsync.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

/**
 * Full PostgreSQL + Flyway + Spring Boot integration test.
 * Automatically skipped on environments without Docker.
 */
@SpringBootTest
@ActiveProfiles("test")
@Testcontainers(disabledWithoutDocker = true)
class AuthPostgresIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired private AuthenticationService authenticationService;
    @Autowired private UserRepository userRepository;

    @MockitoBean private EmailService emailService;

    @Test
    void fullSignupVerifyLoginRefreshLogoutLifecycle() {
        String email = "pgtest@flatsync.in";

        authenticationService.signUp(
                SignUpRequestDTO.builder()
                        .fullName("Kiran Reddy")
                        .email(email)
                        .password("StrongPostgresPass123")
                        .build(),
                "10.0.0.1"
        );

        ArgumentCaptor<String> otpCaptor = ArgumentCaptor.forClass(String.class);
        verify(emailService).sendVerificationOtpEmail(
                eq(email), eq("Kiran Reddy"), otpCaptor.capture(), eq(5));

        authenticationService.verifyEmailOtp(
                VerifyOtpRequestDTO.builder().email(email).otp(otpCaptor.getValue()).build()
        );

        User verified = userRepository.findByEmail(email).orElseThrow();
        assertThat(verified.isEmailVerified()).isTrue();
        assertThat(verified.getAccountStatus()).isEqualTo(AccountStatus.ACTIVE);

        var session = authenticationService.login(
                LoginRequestDTO.builder().email(email).password("StrongPostgresPass123").build()
        );
        assertThat(session.response().getAccessToken()).isNotBlank();
        assertThat(session.rawSessionToken()).isNotBlank();

        // Simulate 20 rapid reloads / interrupted requests against /auth/session
        for (int i = 0; i < 20; i++) {
            var restored = authenticationService.restoreSession(session.rawSessionToken());
            assertThat(restored.getAccessToken()).isNotBlank();
        }

        // Refresh token rotation still works independently
        var refreshed = authenticationService.refreshToken(session.rawRefreshToken());
        assertThat(refreshed.response().getAccessToken()).isNotBlank();
        assertThat(refreshed.rawRefreshToken()).isNotEqualTo(session.rawRefreshToken());

        var logout = authenticationService.logout(refreshed.rawRefreshToken(), session.rawSessionToken());
        assertThat(logout.isLoggedOut()).isTrue();
    }
}
