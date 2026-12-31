package com.flatsync.integration.email.serviceimpl;

import com.flatsync.integration.email.enums.EmailTemplateType;
import com.flatsync.integration.email.exception.EmailDeliveryException;
import com.flatsync.integration.email.requestdtos.EmailRequestDTO;
import com.flatsync.integration.email.responsedtos.EmailResponseDTO;
import com.flatsync.integration.email.service.EmailService;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailServiceImpl implements EmailService {

    private final JavaMailSender mailSender;
    private final TemplateEngine templateEngine;

    @Value("${app.mail.from:no-reply@flatsync.in}")
    private String fromAddress;

    @Value("${app.mail.from-name:FlatSync}")
    private String fromName;

    @Value("${app.frontend-url:http://localhost:5173}")
    private String frontendUrl;

    @Override
    public EmailResponseDTO sendTemplatedEmail(EmailRequestDTO request) {
        try {
            Context context = new Context();
            if (request.getVariables() != null) {
                context.setVariables(request.getVariables());
            }
            String htmlBody = templateEngine.process(request.getTemplateType().getTemplatePath(), context);

            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(
                    message,
                    MimeMessageHelper.MULTIPART_MODE_MIXED_RELATED,
                    StandardCharsets.UTF_8.name()
            );
            helper.setFrom(new InternetAddress(fromAddress, fromName));
            helper.setTo(request.getTo());
            helper.setSubject(request.getSubject());
            helper.setText(htmlBody, true);

            mailSender.send(message);
            log.info("Sent email template={} to={}", request.getTemplateType(), maskEmail(request.getTo()));

            return EmailResponseDTO.builder()
                    .sent(true)
                    .recipient(request.getTo())
                    .sentAt(Instant.now())
                    .build();
        } catch (MailException ex) {
            throw new EmailDeliveryException("SMTP delivery failed", ex);
        } catch (Exception ex) {
            throw new EmailDeliveryException("Failed to prepare email message", ex);
        }
    }

    @Override
    public void sendVerificationOtpEmail(String to, String fullName, String otp, int expirationMinutes) {
        sendTemplatedEmail(EmailRequestDTO.builder()
                .to(to)
                .subject("Verify your FlatSync email address")
                .templateType(EmailTemplateType.VERIFY_EMAIL)
                .variables(Map.of(
                        "fullName", fullName,
                        "otp", otp,
                        "expirationMinutes", expirationMinutes
                ))
                .build());
    }

    @Override
    public void sendPasswordResetOtpEmail(String to, String fullName, String otp, int expirationMinutes) {
        sendTemplatedEmail(EmailRequestDTO.builder()
                .to(to)
                .subject("Your FlatSync password reset code")
                .templateType(EmailTemplateType.PASSWORD_RESET_OTP)
                .variables(Map.of(
                        "fullName", fullName,
                        "otp", otp,
                        "expirationMinutes", expirationMinutes
                ))
                .build());
    }

    @Override
    public void sendPasswordChangedEmail(String to, String fullName) {
        try {
            sendTemplatedEmail(EmailRequestDTO.builder()
                    .to(to)
                    .subject("Your FlatSync password was updated")
                    .templateType(EmailTemplateType.PASSWORD_CHANGED)
                    .variables(Map.of("fullName", fullName))
                    .build());
        } catch (EmailDeliveryException ex) {
            log.warn("Password change notification email could not be delivered to={}", maskEmail(to));
        }
    }

    @Override
    public void sendWelcomeEmail(String to, String fullName) {
        try {
            sendTemplatedEmail(EmailRequestDTO.builder()
                    .to(to)
                    .subject("Welcome to FlatSync")
                    .templateType(EmailTemplateType.WELCOME)
                    .variables(Map.of(
                            "fullName", fullName,
                            "frontendUrl", frontendUrl
                    ))
                    .build());
        } catch (EmailDeliveryException ex) {
            log.warn("Welcome email could not be delivered to={}", maskEmail(to));
        }
    }

    @Override
    public void sendAdminInvitationEmail(String to, String fullName, String activationUrl, int expiryHours) {
        sendTemplatedEmail(EmailRequestDTO.builder()
                .to(to)
                .subject("Welcome to FlatSync Administration")
                .templateType(EmailTemplateType.ADMIN_INVITATION)
                .variables(Map.of(
                        "fullName", fullName,
                        "activationUrl", activationUrl,
                        "expiryHours", expiryHours
                ))
                .build());
    }

    @Override
    public void sendAdminLoginOtpEmail(String to, String fullName, String otp, int expirationMinutes) {
        sendTemplatedEmail(EmailRequestDTO.builder()
                .to(to)
                .subject("FlatSync Administration — Sign-in Verification Code")
                .templateType(EmailTemplateType.ADMIN_LOGIN_OTP)
                .variables(Map.of(
                        "fullName", fullName,
                        "otp", otp,
                        "expirationMinutes", expirationMinutes
                ))
                .build());
    }

    @Override
    public void sendAdminPasswordResetOtpEmail(String to, String fullName, String otp, int expirationMinutes) {
        sendTemplatedEmail(EmailRequestDTO.builder()
                .to(to)
                .subject("FlatSync Administration — Password Recovery Code")
                .templateType(EmailTemplateType.ADMIN_PASSWORD_RESET)
                .variables(Map.of(
                        "fullName", fullName,
                        "otp", otp,
                        "expirationMinutes", expirationMinutes
                ))
                .build());
    }

    @Override
    public void sendAdminPasswordChangedEmail(String to, String fullName) {
        try {
            sendTemplatedEmail(EmailRequestDTO.builder()
                    .to(to)
                    .subject("FlatSync Administration — Password Updated")
                    .templateType(EmailTemplateType.ADMIN_PASSWORD_CHANGED)
                    .variables(Map.of("fullName", fullName))
                    .build());
        } catch (EmailDeliveryException ex) {
            log.warn("Admin password changed email could not be delivered to={}", maskEmail(to));
        }
    }

    @Override
    public void sendAdminAccountSuspendedEmail(String to, String fullName, String reason) {
        try {
            sendTemplatedEmail(EmailRequestDTO.builder()
                    .to(to)
                    .subject("FlatSync Administration — Account Suspended")
                    .templateType(EmailTemplateType.ADMIN_ACCOUNT_SUSPENDED)
                    .variables(Map.of(
                            "fullName", fullName,
                            "reason", reason != null ? reason : "Administrative action"
                    ))
                    .build());
        } catch (EmailDeliveryException ex) {
            log.warn("Admin suspended email could not be delivered to={}", maskEmail(to));
        }
    }

    @Override
    public void sendAdminAccountReactivatedEmail(String to, String fullName) {
        try {
            sendTemplatedEmail(EmailRequestDTO.builder()
                    .to(to)
                    .subject("FlatSync Administration — Account Reactivated")
                    .templateType(EmailTemplateType.ADMIN_ACCOUNT_REACTIVATED)
                    .variables(Map.of("fullName", fullName))
                    .build());
        } catch (EmailDeliveryException ex) {
            log.warn("Admin reactivated email could not be delivered to={}", maskEmail(to));
        }
    }

    private String maskEmail(String email) {
        if (email == null) return "";
        int at = email.indexOf('@');
        if (at <= 1) return "***";
        return email.charAt(0) + "***" + email.substring(at);
    }
}
