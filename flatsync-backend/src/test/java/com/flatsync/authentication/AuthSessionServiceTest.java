package com.flatsync.authentication;

import com.flatsync.authentication.entity.AuthSession;
import com.flatsync.authentication.repository.AuthSessionRepository;
import com.flatsync.authentication.service.AuthSessionService;
import com.flatsync.authentication.serviceimpl.AuthSessionServiceImpl;
import com.flatsync.authentication.serviceimpl.RefreshTokenServiceImpl;
import com.flatsync.exception.UnauthorizedException;
import com.flatsync.user.entity.User;
import com.flatsync.user.enums.AccountStatus;
import com.flatsync.user.enums.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthSessionServiceTest {

    @Mock
    private AuthSessionRepository authSessionRepository;

    private AuthSessionServiceImpl authSessionService;
    private User activeUser;

    @BeforeEach
    void setUp() {
        authSessionService = new AuthSessionServiceImpl(authSessionRepository);
        ReflectionTestUtils.setField(authSessionService, "sessionExpirationDays", 7L);

        activeUser = User.builder()
                .fullName("Ananya Sharma")
                .email("ananya@flatsync.in")
                .passwordHash("hashed")
                .role(Role.USER)
                .accountStatus(AccountStatus.ACTIVE)
                .emailVerified(true)
                .build();
        activeUser.setId(UUID.randomUUID());
    }

    @Test
    void createSession_storesOnlyHashAndReturnsOpaqueToken() {
        ArgumentCaptor<AuthSession> captor = ArgumentCaptor.forClass(AuthSession.class);
        when(authSessionRepository.save(captor.capture())).thenAnswer(inv -> inv.getArgument(0));

        AuthSessionService.IssuedSession issued = authSessionService.createSession(activeUser);

        assertThat(issued.rawToken()).isNotBlank();
        assertThat(issued.maxAgeSeconds()).isEqualTo(7L * 24 * 60 * 60);
        assertThat(captor.getValue().getSessionTokenHash())
                .isEqualTo(RefreshTokenServiceImpl.sha256Hex(issued.rawToken()))
                .isNotEqualTo(issued.rawToken());
    }

    @Test
    void validateAndTouchSession_handles20ConcurrentRapidRestorationsWithoutRevocation() throws Exception {
        String raw = "valid-session-token-abc";
        AuthSession stored = AuthSession.builder()
                .user(activeUser)
                .sessionTokenHash(RefreshTokenServiceImpl.sha256Hex(raw))
                .expiresAt(Instant.now().plusSeconds(3600))
                .lastSeenAt(Instant.now())
                .build();
        stored.setId(UUID.randomUUID());

        when(authSessionRepository.findBySessionTokenHashWithUser(stored.getSessionTokenHash()))
                .thenReturn(Optional.of(stored));

        ExecutorService pool = Executors.newFixedThreadPool(10);
        try {
            List<Callable<User>> tasks = new ArrayList<>();
            for (int i = 0; i < 20; i++) {
                tasks.add(() -> authSessionService.validateAndTouchSession(raw));
            }
            List<Future<User>> results = pool.invokeAll(tasks);
            for (Future<User> future : results) {
                assertThat(future.get().getId()).isEqualTo(activeUser.getId());
            }
        } finally {
            pool.shutdown();
        }

        assertThat(stored.getRevokedAt()).isNull();
    }

    @Test
    void validateAndTouchSession_rejectsRevokedSession() {
        String raw = "revoked-session-token";
        AuthSession revoked = AuthSession.builder()
                .user(activeUser)
                .sessionTokenHash(RefreshTokenServiceImpl.sha256Hex(raw))
                .expiresAt(Instant.now().plusSeconds(3600))
                .revokedAt(Instant.now().minusSeconds(10))
                .lastSeenAt(Instant.now().minusSeconds(20))
                .build();

        when(authSessionRepository.findBySessionTokenHashWithUser(revoked.getSessionTokenHash()))
                .thenReturn(Optional.of(revoked));

        assertThatThrownBy(() -> authSessionService.validateAndTouchSession(raw))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessageContaining("session has ended");
    }

    @Test
    void validateAndTouchSession_rejectsAndRevokesExpiredSession() {
        String raw = "expired-session-token";
        AuthSession expired = AuthSession.builder()
                .user(activeUser)
                .sessionTokenHash(RefreshTokenServiceImpl.sha256Hex(raw))
                .expiresAt(Instant.now().minusSeconds(5))
                .lastSeenAt(Instant.now().minusSeconds(60))
                .build();

        when(authSessionRepository.findBySessionTokenHashWithUser(expired.getSessionTokenHash()))
                .thenReturn(Optional.of(expired));

        assertThatThrownBy(() -> authSessionService.validateAndTouchSession(raw))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessageContaining("expired");
        verify(authSessionRepository).revokeByTokenHash(eq(expired.getSessionTokenHash()), any());
    }

    @Test
    void validateAndTouchSession_rejectsSuspendedUserSession() {
        activeUser.setAccountStatus(AccountStatus.SUSPENDED);
        String raw = "suspended-session-token";
        AuthSession stored = AuthSession.builder()
                .user(activeUser)
                .sessionTokenHash(RefreshTokenServiceImpl.sha256Hex(raw))
                .expiresAt(Instant.now().plusSeconds(3600))
                .lastSeenAt(Instant.now())
                .build();

        when(authSessionRepository.findBySessionTokenHashWithUser(stored.getSessionTokenHash()))
                .thenReturn(Optional.of(stored));

        assertThatThrownBy(() -> authSessionService.validateAndTouchSession(raw))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessageContaining("not active");
        verify(authSessionRepository).revokeByTokenHash(eq(stored.getSessionTokenHash()), any());
    }
}
