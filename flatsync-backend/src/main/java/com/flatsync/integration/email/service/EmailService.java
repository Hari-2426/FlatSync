package com.flatsync.integration.email.service;

import com.flatsync.integration.email.requestdtos.EmailRequestDTO;
import com.flatsync.integration.email.responsedtos.EmailResponseDTO;

public interface EmailService {

    EmailResponseDTO sendTemplatedEmail(EmailRequestDTO request);

    void sendVerificationOtpEmail(String to, String fullName, String otp, int expirationMinutes);

    void sendPasswordResetOtpEmail(String to, String fullName, String otp, int expirationMinutes);

    void sendPasswordChangedEmail(String to, String fullName);

    void sendWelcomeEmail(String to, String fullName);

    void sendAdminInvitationEmail(String to, String fullName, String activationUrl, int expiryHours);

    void sendAdminLoginOtpEmail(String to, String fullName, String otp, int expirationMinutes);

    void sendAdminPasswordResetOtpEmail(String to, String fullName, String otp, int expirationMinutes);

    void sendAdminPasswordChangedEmail(String to, String fullName);

    void sendAdminAccountSuspendedEmail(String to, String fullName, String reason);

    void sendAdminAccountReactivatedEmail(String to, String fullName);
}
