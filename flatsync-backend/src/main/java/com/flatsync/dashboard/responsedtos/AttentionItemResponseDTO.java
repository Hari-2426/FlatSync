package com.flatsync.dashboard.responsedtos;

import com.flatsync.dashboard.enums.AttentionPriority;
import com.flatsync.dashboard.enums.AttentionType;
import com.flatsync.dashboard.enums.DashboardActionType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AttentionItemResponseDTO {
    private String id;
    private String dedupKey;
    private AttentionType type;
    private AttentionPriority priority;
    private int priorityRank;
    private String category; // FINANCIAL | HOUSEHOLD | TASKS | FLATMATE | PROPERTY
    private String title;
    private String subtitle;
    private String timestampLabel;
    private Instant sortTimestamp;
    private String actionLabel;
    private DashboardActionType actionType;
    private String navigateTo;
    private UUID referenceId;
    private UUID secondaryReferenceId;
    private String actorName;
    private String actorAvatarUrl;
    private BigDecimal amount;
    private boolean overdue;
    private String targetUserName;
    private String paymentMethod;
}
