package com.flatsync.authentication.constants;

public final class AuthConstants {

    public static final String GENERIC_INVALID_CREDENTIALS = "Invalid email address or password.";
    public static final String GENERIC_FORGOT_PASSWORD_MESSAGE =
            "If an account exists with this email, a reset code has been sent.";
    public static final String GENERIC_RESEND_OTP_MESSAGE =
            "If your account is eligible, a new verification code has been sent.";

    public static final String PASSWORD_REGEX =
            "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).{12,128}$";
    public static final String PASSWORD_POLICY_MESSAGE =
            "Password must be at least 12 characters and include uppercase, lowercase, and a number.";

    public static final String OTP_REGEX = "^\\d{6}$";

    private AuthConstants() {
    }
}
