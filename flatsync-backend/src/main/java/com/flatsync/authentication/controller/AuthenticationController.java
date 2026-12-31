package com.flatsync.authentication.controller;

import com.flatsync.authentication.constants.AuthConstants;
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
import com.flatsync.authentication.service.AuthenticationService;
import com.flatsync.common.constants.AppConstants;
import com.flatsync.common.responsedtos.ApiResponseDTO;
import com.flatsync.exception.ForbiddenException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping(AppConstants.AUTH_BASE)
@RequiredArgsConstructor
@Tag(name = "Authentication", description = "Signup, Email OTP Verification, Login, JWT Refresh, Password Recovery & Logout")
public class AuthenticationController {

    private final AuthenticationService authenticationService;

    @Value("${app.security.cookie.name:flatsync_refresh_token}")
    private String refreshCookieName;

    @Value("${app.security.session-cookie.name:flatsync_session}")
    private String sessionCookieName;

    @Value("${app.security.cookie.secure:false}")
    private boolean cookieSecure;

    @Value("${app.security.cookie.same-site:Lax}")
    private String cookieSameSite;

    @Value("${app.security.cookie.path:/api/v1/auth}")
    private String cookiePath;

    @Value("${app.cors.allowed-origins:http://localhost:5173,http://127.0.0.1:5173}")
    private String allowedOriginsRaw;

    @PostMapping("/signup")
    @Operation(summary = "Register a new user account and send a 6-digit email verification OTP")
    public ResponseEntity<ApiResponseDTO<SignUpResponseDTO>> signUp(
            @Valid @RequestBody SignUpRequestDTO request,
            HttpServletRequest servletRequest
    ) {
        SignUpResponseDTO data = authenticationService.signUp(request, extractClientIp(servletRequest));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponseDTO.ok("Account created. Please verify your email address.", data));
    }

    @PostMapping("/verify-otp")
    @Operation(summary = "Verify email address using a 6-digit OTP")
    public ResponseEntity<ApiResponseDTO<VerifyOtpResponseDTO>> verifyOtp(
            @Valid @RequestBody VerifyOtpRequestDTO request
    ) {
        VerifyOtpResponseDTO data = authenticationService.verifyEmailOtp(request);
        return ResponseEntity.ok(ApiResponseDTO.ok("Email verified successfully.", data));
    }

    @PostMapping("/resend-otp")
    @Operation(summary = "Resend email verification or password reset OTP (60s cooldown enforced)")
    public ResponseEntity<ApiResponseDTO<ResendOtpResponseDTO>> resendOtp(
            @Valid @RequestBody ResendOtpRequestDTO request,
            HttpServletRequest servletRequest
    ) {
        ResendOtpResponseDTO data = authenticationService.resendOtp(request, extractClientIp(servletRequest));
        return ResponseEntity.ok(ApiResponseDTO.ok(AuthConstants.GENERIC_RESEND_OTP_MESSAGE, data));
    }

    @PostMapping("/login")
    @Operation(summary = "Authenticate with email and password; returns JWT access token and sets HttpOnly session + refresh cookies")
    public ResponseEntity<ApiResponseDTO<LoginResponseDTO>> login(
            @Valid @RequestBody LoginRequestDTO request,
            HttpServletResponse servletResponse
    ) {
        AuthenticationService.AuthSessionResult result = authenticationService.login(request);
        addCookie(servletResponse, refreshCookieName, result.rawRefreshToken(), result.refreshMaxAgeSeconds());
        addCookie(servletResponse, sessionCookieName, result.rawSessionToken(), result.sessionMaxAgeSeconds());
        return ResponseEntity.ok(ApiResponseDTO.ok("Login successful", result.response()));
    }

    @PostMapping("/session")
    @Operation(summary = "Idempotently restore an active server-managed session and issue a short-lived JWT access token without rotating the refresh token")
    public ResponseEntity<ApiResponseDTO<RefreshTokenResponseDTO>> restoreSession(
            HttpServletRequest servletRequest
    ) {
        enforceAllowedOrigin(servletRequest);
        String rawSessionToken = readCookie(servletRequest, sessionCookieName);
        RefreshTokenResponseDTO response = authenticationService.restoreSession(rawSessionToken);
        return ResponseEntity.ok(ApiResponseDTO.ok("Session restored successfully", response));
    }

    @PostMapping("/refresh")
    @Operation(summary = "Rotate refresh token cookie and issue a new JWT access token")
    public ResponseEntity<ApiResponseDTO<RefreshTokenResponseDTO>> refresh(
            HttpServletRequest servletRequest,
            HttpServletResponse servletResponse
    ) {
        enforceAllowedOrigin(servletRequest);
        String rawRefreshToken = readCookie(servletRequest, refreshCookieName);
        AuthenticationService.RefreshSessionResult result = authenticationService.refreshToken(rawRefreshToken);
        addCookie(servletResponse, refreshCookieName, result.rawRefreshToken(), result.refreshMaxAgeSeconds());
        return ResponseEntity.ok(ApiResponseDTO.ok("Token refreshed successfully", result.response()));
    }

    @PostMapping("/forgot-password")
    @Operation(summary = "Request a 6-digit password reset OTP (generic response prevents account enumeration)")
    public ResponseEntity<ApiResponseDTO<ForgotPasswordResponseDTO>> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequestDTO request,
            HttpServletRequest servletRequest
    ) {
        ForgotPasswordResponseDTO data = authenticationService.forgotPassword(request, extractClientIp(servletRequest));
        return ResponseEntity.ok(ApiResponseDTO.ok(AuthConstants.GENERIC_FORGOT_PASSWORD_MESSAGE, data));
    }

    @PostMapping("/verify-reset-otp")
    @Operation(summary = "Verify password reset OTP and receive a single-use 10-minute reset token")
    public ResponseEntity<ApiResponseDTO<VerifyResetOtpResponseDTO>> verifyResetOtp(
            @Valid @RequestBody VerifyResetOtpRequestDTO request
    ) {
        VerifyResetOtpResponseDTO data = authenticationService.verifyResetOtp(request);
        return ResponseEntity.ok(ApiResponseDTO.ok("Reset code verified successfully.", data));
    }

    @PostMapping("/reset-password")
    @Operation(summary = "Reset password using the single-use reset token and revoke all active sessions")
    public ResponseEntity<ApiResponseDTO<ResetPasswordResponseDTO>> resetPassword(
            @Valid @RequestBody ResetPasswordRequestDTO request,
            HttpServletResponse servletResponse
    ) {
        ResetPasswordResponseDTO data = authenticationService.resetPassword(request);
        clearCookie(servletResponse, refreshCookieName);
        clearCookie(servletResponse, sessionCookieName);
        return ResponseEntity.ok(ApiResponseDTO.ok("Password updated successfully.", data));
    }

    @PostMapping("/change-password")
    @Operation(summary = "Change password for the authenticated user and revoke all active sessions")
    public ResponseEntity<ApiResponseDTO<ChangePasswordResponseDTO>> changePassword(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody ChangePasswordRequestDTO request,
            HttpServletRequest servletRequest,
            HttpServletResponse servletResponse
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        ChangePasswordResponseDTO data = authenticationService.changePassword(userId, request, extractClientIp(servletRequest));
        clearCookie(servletResponse, refreshCookieName);
        clearCookie(servletResponse, sessionCookieName);
        return ResponseEntity.ok(ApiResponseDTO.ok("Password changed successfully. Please sign in again.", data));
    }

    @PostMapping("/logout")
    @Operation(summary = "Revoke current session and refresh token and clear HttpOnly cookies")
    public ResponseEntity<ApiResponseDTO<LogoutResponseDTO>> logout(
            HttpServletRequest servletRequest,
            HttpServletResponse servletResponse
    ) {
        enforceAllowedOrigin(servletRequest);
        String rawRefreshToken = readCookie(servletRequest, refreshCookieName);
        String rawSessionToken = readCookie(servletRequest, sessionCookieName);
        LogoutResponseDTO data = authenticationService.logout(rawRefreshToken, rawSessionToken);
        clearCookie(servletResponse, refreshCookieName);
        clearCookie(servletResponse, sessionCookieName);
        return ResponseEntity.ok(ApiResponseDTO.ok("Logged out successfully.", data));
    }

    private void addCookie(HttpServletResponse response, String name, String rawToken, long maxAgeSeconds) {
        ResponseCookie cookie = ResponseCookie.from(name, rawToken)
                .httpOnly(true)
                .secure(cookieSecure)
                .sameSite(cookieSameSite)
                .path(cookiePath)
                .maxAge(Duration.ofSeconds(maxAgeSeconds))
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    private void clearCookie(HttpServletResponse response, String name) {
        ResponseCookie cookie = ResponseCookie.from(name, "")
                .httpOnly(true)
                .secure(cookieSecure)
                .sameSite(cookieSameSite)
                .path(cookiePath)
                .maxAge(Duration.ZERO)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    private String readCookie(HttpServletRequest request, String name) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) return null;
        return Arrays.stream(cookies)
                .filter(c -> name.equals(c.getName()))
                .map(Cookie::getValue)
                .findFirst()
                .orElse(null);
    }

    private void enforceAllowedOrigin(HttpServletRequest request) {
        String origin = request.getHeader(HttpHeaders.ORIGIN);
        if (origin == null || origin.isBlank()) {
            // Allow same-origin / non-browser clients (Postman, curl, server-to-server)
            return;
        }
        List<String> allowedOrigins = Arrays.stream(allowedOriginsRaw.split(","))
                .map(String::trim)
                .filter(o -> !o.isEmpty())
                .toList();
        if (!allowedOrigins.contains(origin)) {
            throw new ForbiddenException("INVALID_ORIGIN", "Cross-origin credentialed request rejected.");
        }
    }

    private String extractClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
