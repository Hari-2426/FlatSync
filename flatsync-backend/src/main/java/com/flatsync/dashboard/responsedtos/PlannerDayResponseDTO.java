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
public class PlannerDayResponseDTO {
    private LocalDate date;
    private String dayAbbreviation; // Mon, Tue, ...
    private String fullDateLabel; // Wednesday, 30 December
    private int dayNumber;
    private boolean today;
    private int totalCount;
    private int completedCount;
    private int pendingCount;
    private int overdueCount;
    private boolean allCompleted;
    private boolean hasPending;
    private boolean hasOverdue;
    private List<PlannerTaskResponseDTO> tasks;
}
