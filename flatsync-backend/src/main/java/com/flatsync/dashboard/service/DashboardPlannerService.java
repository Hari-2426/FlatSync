package com.flatsync.dashboard.service;

import com.flatsync.dashboard.responsedtos.WeeklyPlannerResponseDTO;

import java.time.LocalDate;
import java.util.UUID;

public interface DashboardPlannerService {
    WeeklyPlannerResponseDTO getWeeklyPlanner(UUID userId, LocalDate weekStart);
}
