package com.flatsync.task.responsedtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TaskReportResponseDTO {
    private String period; // THIS_WEEK | THIS_MONTH | LAST_MONTH
    private long totalTasks;
    private long completedTasks;
    private long pendingTasks;
    private long overdueTasks;
    private long futureTasks;
    private long completedOnTime;
    private int completionPercentage;
    private List<MemberContributionDTO> members;
    private List<CategoryDistributionDTO> categories;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MemberContributionDTO {
        private UUID userId;
        private String displayName;
        private String avatarUrl;
        private boolean activeMember;
        private long assignedTotal;
        private long completedCount;
        private long completedOnTime;
        private long overdueCount;
        private int completionPercentage;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CategoryDistributionDTO {
        private String category;
        private String label;
        private long totalCount;
        private long completedCount;
    }
}
