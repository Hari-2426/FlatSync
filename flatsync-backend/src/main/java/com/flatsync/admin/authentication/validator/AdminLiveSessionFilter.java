package com.flatsync.admin.authentication.validator;

import com.flatsync.admin.authentication.entity.AdminSession;
import com.flatsync.admin.authentication.repository.AdminSessionRepository;
import com.flatsync.user.entity.User;
import com.flatsync.user.enums.AccountStatus;
import com.flatsync.user.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;

/**
 * Enforces immediate server-side revocation, active account status,
 * and mandatory initial password replacement on every authenticated
 * /api/v1/admin/** request — even if the JWT has not yet expired.
 */
@RequiredArgsConstructor
public class AdminLiveSessionFilter extends OncePerRequestFilter {

    private static final Set<String> ALLOWED_WHEN_MUST_CHANGE_PWD = Set.of(
            "/api/v1/admin/auth/change-initial-password",
            "/api/v1/admin/auth/me",
            "/api/v1/admin/auth/logout",
            "/api/v1/admin/auth/session",
            "/api/v1/admin/auth/refresh"
    );

    private final AdminSessionRepository sessionRepository;
    private final UserRepository userRepository;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && auth.getPrincipal() instanceof Jwt jwt) {
            String sidRaw = jwt.getClaimAsString("sid");
            UUID adminId;
            UUID sessionId;
            try {
                adminId = UUID.fromString(jwt.getSubject());
                sessionId = sidRaw != null ? UUID.fromString(sidRaw) : null;
            } catch (Exception ex) {
                writeJson(response, 401, "SESSION_INVALID", "Invalid administrator token.");
                return;
            }

            if (sessionId == null) {
                writeJson(response, 401, "SESSION_INVALID", "Missing administrator session binding.");
                return;
            }

            AdminSession session = sessionRepository.findById(sessionId).orElse(null);
            if (session == null || !session.getAdministrator().getId().equals(adminId) || !session.isActive(Instant.now())) {
                writeJson(response, 401, "SESSION_REVOKED", "Administrator session has been revoked or expired.");
                return;
            }

            User admin = userRepository.findById(adminId).orElse(null);
            if (admin == null || !admin.getRole().isPlatformAdmin() || admin.getAccountStatus() != AccountStatus.ACTIVE) {
                writeJson(response, 403, "ACCOUNT_UNAVAILABLE", "Administrator account is no longer active.");
                return;
            }

            String path = request.getRequestURI();
            if (admin.isMustChangePassword() && !ALLOWED_WHEN_MUST_CHANGE_PWD.contains(path)) {
                writeJson(response, 403, "PASSWORD_CHANGE_REQUIRED",
                        "You must replace your initial password before accessing FlatSync Administration.");
                return;
            }
        }
        filterChain.doFilter(request, response);
    }

    private void writeJson(HttpServletResponse response, int status, String code, String message) throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(
                "{\"success\":false,\"code\":\"" + code + "\",\"message\":\"" + message + "\"}"
        );
    }
}
