package com.flatsync.dashboard.responsedtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WeeklyPlannerResponseDTO {
    private boolean available;
    private String timezone;
    private LocalDate today;
    private LocalDate weekStart;
    private LocalDate weekEnd;
    private String weekLabel;
    private List<PlannerDayResponseDTO> days;
}
