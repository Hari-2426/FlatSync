package com.flatsync.admin.authentication.constants;

public final class AdminAuthConstants {
    private AdminAuthConstants() {}

    public static final String TOKEN_USE_ADMIN_ACCESS = "admin_access";
    public static final String GENERIC_INVALID_CREDENTIALS = "Invalid email or password.";
    public static final String GENERIC_OTP_SENT = "If an eligible administrator account exists, a verification code has been sent.";
    public static final String GENERIC_OTP_INVALID = "The verification code is incorrect or expired.";
    public static final String PASSWORD_POLICY_MSG =
            "Password must be 12–128 characters and include uppercase, lowercase, a digit, and a special character.";
}
