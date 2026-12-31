package com.flatsync.integration.email.enums;

public enum EmailTemplateType {
    VERIFY_EMAIL("email/verify-email"),
    PASSWORD_RESET_OTP("email/password-reset-otp"),
    PASSWORD_CHANGED("email/password-changed"),
    WELCOME("email/welcome"),
    ADMIN_INVITATION("email/admin-invitation"),
    ADMIN_LOGIN_OTP("email/admin-login-otp"),
    ADMIN_PASSWORD_RESET("email/admin-password-reset"),
    ADMIN_PASSWORD_CHANGED("email/admin-password-changed"),
    ADMIN_ACCOUNT_SUSPENDED("email/admin-account-suspended"),
    ADMIN_ACCOUNT_REACTIVATED("email/admin-account-reactivated");

    private final String templatePath;

    EmailTemplateType(String templatePath) {
        this.templatePath = templatePath;
    }

    public String getTemplatePath() {
        return templatePath;
    }
}
