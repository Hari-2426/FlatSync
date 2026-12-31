package com.flatsync.user.enums;

public enum Role {
    USER,
    ADMIN,
    SUPER_ADMIN;

    public boolean isPlatformAdmin() {
        return this == ADMIN || this == SUPER_ADMIN;
    }
}
