package com.flatsync.household.constants;

public final class HouseholdConstants {

    private HouseholdConstants() {
    }

    public static final int MIN_MEMBERS = 1;
    public static final int MAX_MEMBERS = 20;
    public static final int INVITATION_VALIDITY_HOURS = 48;
    public static final int ADMIN_TRANSFER_VALIDITY_HOURS = 48;
    public static final int MAX_FAILED_INVITE_ATTEMPTS_PER_10_MIN = 10;
    public static final int DEFAULT_ACTIVITY_LIMIT = 20;
    public static final int MAX_ACTIVITY_LIMIT = 50;

    public static final String REF_HOUSEHOLD = "HOUSEHOLD";
    public static final String REF_HOUSEHOLD_JOIN_REQUEST = "HOUSEHOLD_JOIN_REQUEST";
    public static final String REF_HOUSEHOLD_INVITATION = "HOUSEHOLD_INVITATION";
    public static final String REF_HOUSEHOLD_TRANSFER = "HOUSEHOLD_TRANSFER";
}
