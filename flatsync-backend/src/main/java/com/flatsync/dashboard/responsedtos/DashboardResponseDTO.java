package com.flatsync.dashboard.responsedtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardResponseDTO {
    private DailySummaryResponseDTO summary;
    private AttentionSummaryResponseDTO attention;
    private FinancialOverviewResponseDTO financial;
    private WeeklyPlannerResponseDTO planner;
}
