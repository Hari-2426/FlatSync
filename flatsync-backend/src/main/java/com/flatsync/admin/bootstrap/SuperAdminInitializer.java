package com.flatsync.admin.bootstrap;

import com.flatsync.user.entity.User;
import com.flatsync.user.enums.AccountStatus;
import com.flatsync.user.enums.Role;
import com.flatsync.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * One-time, opt-in Super Admin bootstrap runner.
 * - Disabled by default (FLATSYNC_SUPER_ADMIN_BOOTSTRAP_ENABLED=false).
 * - Never logs plaintext passwords.
 * - Never overwrites an existing Super Admin account or password.
 * - Never silently promotes an existing normal USER account.
 * - Relies on PostgreSQL partial unique index (uq_users_single_super_admin)
 *   to guarantee exactly one Super Admin under concurrent startup.
 */
@Slf4j
@Component
@Order(10)
@RequiredArgsConstructor
public class SuperAdminInitializer implements ApplicationRunner {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final Pattern UPPER = Pattern.compile("[A-Z]");
    private static final Pattern LOWER = Pattern.compile("[a-z]");
    private static final Pattern DIGIT = Pattern.compile("[0-9]");
    private static final Pattern SPECIAL = Pattern.compile("[^A-Za-z0-9]");

    private final SuperAdminProperties properties;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!properties.isEnabled()) {
            return;
        }

        if (userRepository.existsByRole(Role.SUPER_ADMIN)) {
            log.info("Super Admin already exists — skipping bootstrap initialization.");
            return;
        }

        String name = properties.getName() == null ? "" : properties.getName().trim();
        String email = properties.getEmail() == null ? "" : properties.getEmail().trim().toLowerCase(Locale.ROOT);
        String rawPassword = properties.getPassword() == null ? "" : properties.getPassword();

        if (name.length() < 2 || name.length() > 100) {
            throw new IllegalStateException("FLATSYNC_SUPER_ADMIN_NAME must be between 2 and 100 characters when bootstrap is enabled.");
        }
        if (!EMAIL_PATTERN.matcher(email).matches()) {
            throw new IllegalStateException("FLATSYNC_SUPER_ADMIN_EMAIL must be a valid email address when bootstrap is enabled.");
        }
        validateInitialPasswordPolicy(rawPassword);

        if (userRepository.existsByEmail(email)) {
            throw new IllegalStateException(
                    "Super Admin bootstrap refused: an account with the configured email already exists. Existing accounts are never promoted automatically.");
        }

        User superAdmin = User.builder()
                .fullName(name)
                .email(email)
                .passwordHash(passwordEncoder.encode(rawPassword))
                .role(Role.SUPER_ADMIN)
                .accountStatus(AccountStatus.ACTIVE)
                .emailVerified(false)
                .mustChangePassword(true)
                .failedLoginAttempts(0)
                .build();

        try {
            userRepository.saveAndFlush(superAdmin);
            log.info("Initial Super Admin account created (email masked, mustChangePassword=true). Disable FLATSYNC_SUPER_ADMIN_BOOTSTRAP_ENABLED and remove the initial password variable now.");
        } catch (DataIntegrityViolationException ex) {
            // Another instance won the concurrent bootstrap race safely
            log.info("Concurrent Super Admin bootstrap detected — keeping the existing Super Admin account.");
        }
    }

    private void validateInitialPasswordPolicy(String password) {
        boolean valid = password.length() >= 12
                && password.length() <= 128
                && UPPER.matcher(password).find()
                && LOWER.matcher(password).find()
                && DIGIT.matcher(password).find()
                && SPECIAL.matcher(password).find();
        if (!valid) {
            throw new IllegalStateException(
                    "FLATSYNC_SUPER_ADMIN_PASSWORD does not meet policy (12–128 chars, upper, lower, digit, and special character required).");
        }
    }
}
