package com.flatsync.common.constants;

public final class AppConstants {

    public static final String API_V1 = "/api/v1";
    public static final String AUTH_BASE = API_V1 + "/auth";
    public static final String USERS_BASE = API_V1 + "/users";

    public static final int PASSWORD_MIN_LENGTH = 12;
    public static final int OTP_LENGTH = 6;

    private AppConstants() {
    }
}
