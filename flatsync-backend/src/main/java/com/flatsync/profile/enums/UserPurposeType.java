package com.flatsync.profile.enums;

public enum UserPurposeType {
    FIND_FLAT,
    FIND_FLATMATE,
    LIST_FLAT,
    MANAGE_FLAT;

    public boolean requiresDiscoverySteps() {
        return this == FIND_FLAT || this == FIND_FLATMATE;
    }
}
