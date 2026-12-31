package com.flatsync.authentication.service;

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

import java.util.UUID;

public interface AuthenticationService {

    SignUpResponseDTO signUp(SignUpRequestDTO request, String clientIp);

    VerifyOtpResponseDTO verifyEmailOtp(VerifyOtpRequestDTO request);

    ResendOtpResponseDTO resendOtp(ResendOtpRequestDTO request, String clientIp);

    AuthSessionResult login(LoginRequestDTO request);

    RefreshTokenResponseDTO restoreSession(String rawSessionToken);

    RefreshSessionResult refreshToken(String rawRefreshToken);

    ForgotPasswordResponseDTO forgotPassword(ForgotPasswordRequestDTO request, String clientIp);

    VerifyResetOtpResponseDTO verifyResetOtp(VerifyResetOtpRequestDTO request);

    ResetPasswordResponseDTO resetPassword(ResetPasswordRequestDTO request);

    ChangePasswordResponseDTO changePassword(UUID userId, ChangePasswordRequestDTO request, String clientIp);

    LogoutResponseDTO logout(String rawRefreshToken, String rawSessionToken);

    record AuthSessionResult(
            LoginResponseDTO response,
            String rawRefreshToken,
            long refreshMaxAgeSeconds,
            String rawSessionToken,
            long sessionMaxAgeSeconds
    ) {
    }

    record RefreshSessionResult(RefreshTokenResponseDTO response, String rawRefreshToken, long refreshMaxAgeSeconds) {
    }
}
