package com.flatsync.admin.authentication.service;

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

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface AdminAuthService {

    record IssuedAdminAuth(
            AdminAuthSessionResponseDTO payload,
            String rawRefreshToken,
            long refreshMaxAgeSeconds,
            String rawSessionToken,
            long sessionMaxAgeSeconds
    ) {}

    AdminOtpChallengeDTO initiateLogin(AdminLoginRequestDTO request, String clientIp);
    IssuedAdminAuth verifyLoginOtp(AdminVerifyOtpRequestDTO request);
    AdminOtpChallengeDTO resendLoginOtp(AdminEmailRequestDTO request, String clientIp);
    AdminAuthSessionResponseDTO restoreSession(String rawSessionToken);
    IssuedAdminAuth refresh(String rawRefreshToken);
    void logout(String rawSessionToken, String rawRefreshToken);

    AdminInvitationPreviewDTO previewInvitation(String rawToken);
    AdminUserSummaryDTO activateAccount(AdminActivateRequestDTO request);

    void changeInitialPassword(UUID adminId, AdminChangeInitialPasswordRequestDTO request);
    AdminOtpChallengeDTO requestChangePasswordOtp(UUID adminId, String clientIp);
    void changePassword(UUID adminId, AdminChangePasswordRequestDTO request);

    AdminOtpChallengeDTO forgotPassword(AdminEmailRequestDTO request, String clientIp);
    Map<String, Object> verifyResetOtp(AdminVerifyOtpRequestDTO request);
    void resetPassword(AdminResetPasswordRequestDTO request);

    AdminUserSummaryDTO getMe(UUID adminId);
    AdminUserSummaryDTO updateMe(UUID adminId, AdminUpdateProfileRequestDTO request);
    List<AdminSessionDTO> listMySessions(UUID adminId, UUID currentSessionId);
    void revokeSession(UUID adminId, UUID sessionId);
    void revokeOtherSessions(UUID adminId, UUID currentSessionId);
    void revokeAllSessionsForAdmin(UUID adminId, String reason);
}
