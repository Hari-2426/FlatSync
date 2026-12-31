package com.flatsync.admin.authentication.controller;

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
import com.flatsync.common.responsedtos.ApiResponseDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/auth")
@RequiredArgsConstructor
@Tag(name = "Admin — Authentication", description = "Separate authentication, OTP, activation, password lifecycle, and session management for FlatSync Administration")
public class AdminAuthController {

    private final AdminAuthService adminAuthService;

    @Value("${app.security.admin.cookie.refresh-name:flatsync_admin_refresh_token}")
    private String refreshCookieName;

    @Value("${app.security.admin.cookie.session-name:flatsync_admin_session}")
    private String sessionCookieName;

    @Value("${app.security.admin.cookie.path:/api/v1/admin/auth}")
    private String cookiePath;

    @Value("${app.security.cookie.secure:false}")
    private boolean cookieSecure;

    @Value("${app.security.cookie.same-site:Lax}")
    private String cookieSameSite;

    @PostMapping("/login")
    @Operation(summary = "Step 1: Verify admin credentials and issue email OTP challenge (no session issued before OTP)")
    public ResponseEntity<ApiResponseDTO<AdminOtpChallengeDTO>> login(
            @Valid @RequestBody AdminLoginRequestDTO request,
            HttpServletRequest httpRequest
    ) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore().cachePrivate())
                .body(ApiResponseDTO.ok("Verification code sent",
                        adminAuthService.initiateLogin(request, clientIp(httpRequest))));
    }

    @PostMapping("/verify-otp")
    @Operation(summary = "Step 2: Verify email OTP and establish isolated admin HttpOnly session")
    public ResponseEntity<ApiResponseDTO<AdminAuthSessionResponseDTO>> verifyOtp(
            @Valid @RequestBody AdminVerifyOtpRequestDTO request,
            HttpServletResponse response
    ) {
        AdminAuthService.IssuedAdminAuth issued = adminAuthService.verifyLoginOtp(request);
        addCookie(response, refreshCookieName, issued.rawRefreshToken(), issued.refreshMaxAgeSeconds());
        addCookie(response, sessionCookieName, issued.rawSessionToken(), issued.sessionMaxAgeSeconds());
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore().cachePrivate())
                .body(ApiResponseDTO.ok("Signed in", issued.payload()));
    }

    @PostMapping("/resend-otp")
    public ResponseEntity<ApiResponseDTO<AdminOtpChallengeDTO>> resendOtp(
            @Valid @RequestBody AdminEmailRequestDTO request,
            HttpServletRequest httpRequest
    ) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore().cachePrivate())
                .body(ApiResponseDTO.ok("Verification code sent",
                        adminAuthService.resendLoginOtp(request, clientIp(httpRequest))));
    }

    @PostMapping("/session")
    @Operation(summary = "Idempotent session restoration without token rotation")
    public ResponseEntity<ApiResponseDTO<AdminAuthSessionResponseDTO>> restoreSession(HttpServletRequest request) {
        String raw = readCookie(request, sessionCookieName);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore().cachePrivate())
                .body(ApiResponseDTO.ok("Session restored", adminAuthService.restoreSession(raw)));
    }

    @PostMapping("/refresh")
    public ResponseEntity<ApiResponseDTO<AdminAuthSessionResponseDTO>> refresh(
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        String raw = readCookie(request, refreshCookieName);
        AdminAuthService.IssuedAdminAuth rotated = adminAuthService.refresh(raw);
        addCookie(response, refreshCookieName, rotated.rawRefreshToken(), rotated.refreshMaxAgeSeconds());
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore().cachePrivate())
                .body(ApiResponseDTO.ok("Token refreshed", rotated.payload()));
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponseDTO<Void>> logout(
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        adminAuthService.logout(readCookie(request, sessionCookieName), readCookie(request, refreshCookieName));
        clearCookie(response, refreshCookieName);
        clearCookie(response, sessionCookieName);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore().cachePrivate())
                .body(ApiResponseDTO.ok("Logged out", null));
    }

    @GetMapping("/activate/preview")
    @Operation(summary = "Read-only invitation token check (never consumes the token)")
    public ResponseEntity<ApiResponseDTO<AdminInvitationPreviewDTO>> previewInvitation(@RequestParam String token) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore().cachePrivate())
                .body(ApiResponseDTO.ok("Invitation checked", adminAuthService.previewInvitation(token)));
    }

    @PostMapping("/activate")
    public ResponseEntity<ApiResponseDTO<AdminUserSummaryDTO>> activate(
            @Valid @RequestBody AdminActivateRequestDTO request
    ) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore().cachePrivate())
                .body(ApiResponseDTO.ok("Account activated successfully", adminAuthService.activateAccount(request)));
    }

    @PostMapping("/change-initial-password")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public ResponseEntity<ApiResponseDTO<Void>> changeInitialPassword(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody AdminChangeInitialPasswordRequestDTO request,
            HttpServletResponse response
    ) {
        adminAuthService.changeInitialPassword(UUID.fromString(jwt.getSubject()), request);
        clearCookie(response, refreshCookieName);
        clearCookie(response, sessionCookieName);
        return ResponseEntity.ok(ApiResponseDTO.ok("Your password has been updated successfully. Please sign in again.", null));
    }

    @PostMapping("/change-password/request-otp")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public ResponseEntity<ApiResponseDTO<AdminOtpChallengeDTO>> requestChangePasswordOtp(
            @AuthenticationPrincipal Jwt jwt,
            HttpServletRequest httpRequest
    ) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore().cachePrivate())
                .body(ApiResponseDTO.ok("Verification code sent",
                        adminAuthService.requestChangePasswordOtp(UUID.fromString(jwt.getSubject()), clientIp(httpRequest))));
    }

    @PostMapping("/change-password")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public ResponseEntity<ApiResponseDTO<Void>> changePassword(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody AdminChangePasswordRequestDTO request,
            HttpServletResponse response
    ) {
        adminAuthService.changePassword(UUID.fromString(jwt.getSubject()), request);
        clearCookie(response, refreshCookieName);
        clearCookie(response, sessionCookieName);
        return ResponseEntity.ok(ApiResponseDTO.ok("Your password has been updated successfully. Please sign in again.", null));
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<ApiResponseDTO<AdminOtpChallengeDTO>> forgotPassword(
            @Valid @RequestBody AdminEmailRequestDTO request,
            HttpServletRequest httpRequest
    ) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore().cachePrivate())
                .body(ApiResponseDTO.ok("If eligible, a recovery code has been sent.",
                        adminAuthService.forgotPassword(request, clientIp(httpRequest))));
    }

    @PostMapping("/verify-reset-otp")
    public ResponseEntity<ApiResponseDTO<Map<String, Object>>> verifyResetOtp(
            @Valid @RequestBody AdminVerifyOtpRequestDTO request
    ) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore().cachePrivate())
                .body(ApiResponseDTO.ok("OTP verified", adminAuthService.verifyResetOtp(request)));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<ApiResponseDTO<Void>> resetPassword(
            @Valid @RequestBody AdminResetPasswordRequestDTO request
    ) {
        adminAuthService.resetPassword(request);
        return ResponseEntity.ok(ApiResponseDTO.ok("Password reset successfully. Please sign in.", null));
    }

    @GetMapping("/me")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public ResponseEntity<ApiResponseDTO<AdminUserSummaryDTO>> getMe(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore().cachePrivate())
                .body(ApiResponseDTO.ok("Profile fetched", adminAuthService.getMe(UUID.fromString(jwt.getSubject()))));
    }

    @PutMapping("/me")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public ResponseEntity<ApiResponseDTO<AdminUserSummaryDTO>> updateMe(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody AdminUpdateProfileRequestDTO request
    ) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Profile updated",
                adminAuthService.updateMe(UUID.fromString(jwt.getSubject()), request)));
    }

    @GetMapping("/sessions")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public ResponseEntity<ApiResponseDTO<List<AdminSessionDTO>>> listSessions(@AuthenticationPrincipal Jwt jwt) {
        UUID sid = parseUuid(jwt.getClaimAsString("sid"));
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore().cachePrivate())
                .body(ApiResponseDTO.ok("Sessions fetched",
                        adminAuthService.listMySessions(UUID.fromString(jwt.getSubject()), sid)));
    }

    @DeleteMapping("/sessions/others")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public ResponseEntity<ApiResponseDTO<Void>> revokeOtherSessions(@AuthenticationPrincipal Jwt jwt) {
        UUID sid = parseUuid(jwt.getClaimAsString("sid"));
        adminAuthService.revokeOtherSessions(UUID.fromString(jwt.getSubject()), sid);
        return ResponseEntity.ok(ApiResponseDTO.ok("Other sessions revoked", null));
    }

    @DeleteMapping("/sessions/{sessionId}")
    @PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
    public ResponseEntity<ApiResponseDTO<Void>> revokeSession(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID sessionId
    ) {
        adminAuthService.revokeSession(UUID.fromString(jwt.getSubject()), sessionId);
        return ResponseEntity.ok(ApiResponseDTO.ok("Session revoked", null));
    }

    private void addCookie(HttpServletResponse response, String name, String value, long maxAgeSeconds) {
        ResponseCookie cookie = ResponseCookie.from(name, value)
                .httpOnly(true)
                .secure(cookieSecure)
                .sameSite(cookieSameSite)
                .path(cookiePath)
                .maxAge(maxAgeSeconds)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    private void clearCookie(HttpServletResponse response, String name) {
        ResponseCookie cookie = ResponseCookie.from(name, "")
                .httpOnly(true)
                .secure(cookieSecure)
                .sameSite(cookieSameSite)
                .path(cookiePath)
                .maxAge(0)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    private String readCookie(HttpServletRequest request, String name) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) return null;
        for (Cookie c : cookies) {
            if (name.equals(c.getName())) return c.getValue();
        }
        return null;
    }

    private String clientIp(HttpServletRequest req) {
        String xf = req.getHeader("X-Forwarded-For");
        if (xf != null && !xf.isBlank()) return xf.split(",")[0].trim();
        return req.getRemoteAddr();
    }

    private UUID parseUuid(String raw) {
        try { return raw != null ? UUID.fromString(raw) : null; }
        catch (Exception e) { return null; }
    }
}
