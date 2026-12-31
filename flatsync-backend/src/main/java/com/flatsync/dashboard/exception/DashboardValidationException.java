package com.flatsync.dashboard.exception;

import com.flatsync.exception.BadRequestException;

public class DashboardValidationException extends BadRequestException {
    public DashboardValidationException(String message) {
        super("INVALID_DASHBOARD_REQUEST", message);
    }
}
