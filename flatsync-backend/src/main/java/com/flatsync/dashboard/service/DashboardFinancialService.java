package com.flatsync.dashboard.service;

import com.flatsync.dashboard.responsedtos.FinancialOverviewResponseDTO;

import java.util.UUID;

public interface DashboardFinancialService {
    FinancialOverviewResponseDTO getFinancialOverview(UUID userId, int months, String scope);
}
