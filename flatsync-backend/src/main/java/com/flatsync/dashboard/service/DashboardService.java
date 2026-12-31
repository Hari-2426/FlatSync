package com.flatsync.dashboard.service;

import com.flatsync.dashboard.responsedtos.DailySummaryResponseDTO;
import com.flatsync.dashboard.responsedtos.DashboardResponseDTO;

import java.time.LocalDate;
import java.util.UUID;

public interface DashboardService {
    DashboardResponseDTO getDashboard(UUID userId, Integer months, String scope, LocalDate weekStart, String timezone);
    DailySummaryResponseDTO getDailySummary(UUID userId, String timezone);
}
