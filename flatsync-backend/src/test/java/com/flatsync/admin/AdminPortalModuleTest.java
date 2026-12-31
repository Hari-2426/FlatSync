package com.flatsync.admin;

import com.flatsync.admin.audit.entity.AdminAuditLog;
import com.flatsync.admin.audit.enums.AuditOutcome;
import com.flatsync.admin.audit.repository.AdminAuditLogRepository;
import com.flatsync.admin.audit.serviceimpl.AdminAuditServiceImpl;
import com.flatsync.admin.authentication.validator.AdminAuthValidator;
import com.flatsync.admin.bootstrap.SuperAdminInitializer;
import com.flatsync.admin.bootstrap.SuperAdminProperties;
import com.flatsync.admin.configuration.repository.PlatformSettingRepository;
import com.flatsync.admin.configuration.requestdtos.UpdatePlatformSettingRequestDTO;
import com.flatsync.admin.configuration.serviceimpl.PlatformSettingServiceImpl;
import com.flatsync.exception.BadRequestException;
import com.flatsync.user.entity.User;
import com.flatsync.user.enums.AccountStatus;
import com.flatsync.user.enums.Role;
import com.flatsync.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminPortalModuleTest {

    @Mock private UserRepository userRepository;
    @Mock private AdminAuditLogRepository auditLogRepository;
    @Mock private PlatformSettingRepository settingRepository;

    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private final AdminAuthValidator validator = new AdminAuthValidator();

    @Test
    void bootstrap_disabledByDefaultCreatesNothing() {
        SuperAdminProperties props = new SuperAdminProperties();
        props.setEnabled(false);
        new SuperAdminInitializer(props, userRepository, encoder).run(null);
        verify(userRepository, never()).saveAndFlush(any());
    }

    @Test
    void bootstrap_createsSingleSuperAdminWithMustChangePassword() {
        SuperAdminProperties props = new SuperAdminProperties();
        props.setEnabled(true);
        props.setName("Platform Owner");
        props.setEmail("owner@example.com");
        props.setPassword("StrongPass!2026");

        when(userRepository.existsByRole(Role.SUPER_ADMIN)).thenReturn(false);
        when(userRepository.existsByEmail("owner@example.com")).thenReturn(false);

        new SuperAdminInitializer(props, userRepository, encoder).run(null);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).saveAndFlush(captor.capture());
        User created = captor.getValue();
        assertThat(created.getRole()).isEqualTo(Role.SUPER_ADMIN);
        assertThat(created.getAccountStatus()).isEqualTo(AccountStatus.ACTIVE);
        assertThat(created.isEmailVerified()).isFalse();
        assertThat(created.isMustChangePassword()).isTrue();
        assertThat(encoder.matches("StrongPass!2026", created.getPasswordHash())).isTrue();
    }

    @Test
    void bootstrap_skipsWhenSuperAdminAlreadyExists() {
        SuperAdminProperties props = new SuperAdminProperties();
        props.setEnabled(true);
        props.setName("Platform Owner");
        props.setEmail("owner@example.com");
        props.setPassword("StrongPass!2026");

        when(userRepository.existsByRole(Role.SUPER_ADMIN)).thenReturn(true);

        new SuperAdminInitializer(props, userRepository, encoder).run(null);
        verify(userRepository, never()).saveAndFlush(any());
    }

    @Test
    void bootstrap_refusesToPromoteExistingUserEmail() {
        SuperAdminProperties props = new SuperAdminProperties();
        props.setEnabled(true);
        props.setName("Platform Owner");
        props.setEmail("existing@example.com");
        props.setPassword("StrongPass!2026");

        when(userRepository.existsByRole(Role.SUPER_ADMIN)).thenReturn(false);
        when(userRepository.existsByEmail("existing@example.com")).thenReturn(true);

        assertThatThrownBy(() -> new SuperAdminInitializer(props, userRepository, encoder).run(null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("never promoted automatically");
    }

    @Test
    void bootstrap_failsSafelyOnWeakPassword() {
        SuperAdminProperties props = new SuperAdminProperties();
        props.setEnabled(true);
        props.setName("Platform Owner");
        props.setEmail("owner@example.com");
        props.setPassword("short");

        when(userRepository.existsByRole(Role.SUPER_ADMIN)).thenReturn(false);
        assertThatThrownBy(() -> new SuperAdminInitializer(props, userRepository, encoder).run(null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("does not meet policy");
    }

    @Test
    void passwordPolicy_enforcesTwelveCharsAndComplexity() {
        validator.validatePassword("ValidAdmin!2026");
        assertThatThrownBy(() -> validator.validatePassword("Short!1a")).isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> validator.validatePassword("nouppercase123!")).isInstanceOf(BadRequestException.class);
    }

    @Test
    void auditService_redactsSensitiveKeys() {
        AdminAuditServiceImpl svc = new AdminAuditServiceImpl(auditLogRepository, userRepository);
        svc.record(UUID.randomUUID(), "TEST", "ADMIN", UUID.randomUUID(),
                Map.of("password", "secret123", "safe", "ok"),
                Map.of("otp", "654321", "accessToken", "jwt", "invitationToken", "raw"),
                "unit test", AuditOutcome.SUCCESS);

        ArgumentCaptor<AdminAuditLog> cap = ArgumentCaptor.forClass(AdminAuditLog.class);
        verify(auditLogRepository).save(cap.capture());
        AdminAuditLog saved = cap.getValue();
        assertThat(saved.getBeforeSnapshot()).containsEntry("password", "[REDACTED]").containsEntry("safe", "ok");
        assertThat(saved.getAfterSnapshot())
                .containsEntry("otp", "[REDACTED]")
                .containsEntry("accessToken", "[REDACTED]")
                .containsEntry("invitationToken", "[REDACTED]");
    }

    @Test
    void platformSettings_rejectsDisallowedKeys() {
        PlatformSettingServiceImpl svc = new PlatformSettingServiceImpl(settingRepository, new AdminAuditServiceImpl(auditLogRepository, userRepository));
        UpdatePlatformSettingRequestDTO req = new UpdatePlatformSettingRequestDTO();
        req.setValue("hack");
        assertThatThrownBy(() -> svc.update(UUID.randomUUID(), "jwt_secret", req))
                .isInstanceOf(BadRequestException.class);
    }
}
