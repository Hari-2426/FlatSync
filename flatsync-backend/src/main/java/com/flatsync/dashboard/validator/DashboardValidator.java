package com.flatsync.dashboard.validator;

import com.flatsync.dashboard.constants.DashboardConstants;
import com.flatsync.dashboard.exception.DashboardValidationException;
import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;

@Component
public class DashboardValidator {

    public int validateMonths(Integer months) {
        if (months == null) {
            return DashboardConstants.DEFAULT_FINANCIAL_MONTHS;
        }
        if (months != 3 && months != 6 && months != 12) {
            throw new DashboardValidationException("Supported financial ranges are 3, 6, or 12 months.");
        }
        return months;
    }

    public String validateScope(String scope) {
        if (scope == null || scope.isBlank()) {
            return DashboardConstants.SCOPE_PERSONAL;
        }
        String norm = scope.trim().toUpperCase();
        if (!DashboardConstants.SCOPE_PERSONAL.equals(norm)
                && !DashboardConstants.SCOPE_HOUSEHOLD.equals(norm)) {
            throw new DashboardValidationException("Supported scopes are PERSONAL or HOUSEHOLD.");
        }
        return norm;
    }

    public ZoneId resolveSafeZone(String timezone) {
        if (timezone == null || timezone.isBlank()) {
            return ZoneId.of(DashboardConstants.DEFAULT_TIMEZONE);
        }
        try {
            return ZoneId.of(timezone.trim());
        } catch (Exception ex) {
            return ZoneId.of(DashboardConstants.DEFAULT_TIMEZONE);
        }
    }

    public LocalDate normalizeWeekStart(LocalDate requested, ZoneId householdZone, LocalDate today) {
        LocalDate base = requested != null ? requested : today;
        return base.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    public int normalizePage(Integer page) {
        if (page == null || page < 0) return 0;
        return page;
    }

    public int normalizePageSize(Integer size, boolean expand) {
        if (expand) return DashboardConstants.MAX_ATTENTION_PAGE_SIZE;
        if (size == null || size <= 0) return DashboardConstants.DEFAULT_ATTENTION_PAGE_SIZE;
        return Math.min(size, DashboardConstants.MAX_ATTENTION_PAGE_SIZE);
    }
}
