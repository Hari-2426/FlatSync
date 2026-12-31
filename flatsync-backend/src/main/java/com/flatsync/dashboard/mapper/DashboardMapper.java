package com.flatsync.dashboard.mapper;

import com.flatsync.dashboard.responsedtos.PlannerTaskResponseDTO;
import com.flatsync.task.enums.TaskStatus;
import com.flatsync.task.responsedtos.TaskResponseDTO;
import com.flatsync.taskrotation.enums.RecurrenceType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

@Component
public class DashboardMapper {

    private static final Locale IN_LOCALE = Locale.forLanguageTag("en-IN");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);

    public String resolveGreeting(LocalTime localTime) {
        int hour = localTime.getHour();
        if (hour >= 5 && hour < 12) return "Good morning";
        if (hour >= 12 && hour < 17) return "Good afternoon";
        if (hour >= 17 && hour < 22) return "Good evening";
        return "Hello";
    }

    public String extractFirstName(String fullName) {
        if (fullName == null || fullName.isBlank()) return "there";
        String trimmed = fullName.trim();
        int space = trimmed.indexOf(' ');
        return space > 0 ? trimmed.substring(0, space) : trimmed;
    }

    public String formatInr(BigDecimal amount) {
        BigDecimal safe = amount != null ? amount.abs() : BigDecimal.ZERO;
        NumberFormat nf = NumberFormat.getCurrencyInstance(IN_LOCALE);
        boolean hasFraction = safe.stripTrailingZeros().scale() > 0;
        nf.setMinimumFractionDigits(hasFraction ? 2 : 0);
        nf.setMaximumFractionDigits(hasFraction ? 2 : 0);
        return nf.format(safe);
    }

    public String formatRelativeTime(Instant timestamp, Instant now) {
        if (timestamp == null) return "";
        long seconds = Duration.between(timestamp, now).getSeconds();
        if (seconds < 0) return "Upcoming";
        if (seconds < 60) return "Just now";
        long mins = seconds / 60;
        if (mins < 60) return mins == 1 ? "1 min ago" : mins + " mins ago";
        long hours = mins / 60;
        if (hours < 24) return hours == 1 ? "1 hr ago" : hours + " hrs ago";
        long days = hours / 24;
        if (days == 1) return "Yesterday";
        if (days < 7) return days + " days ago";
        long weeks = days / 7;
        return weeks == 1 ? "1 wk ago" : weeks + " wks ago";
    }

    public String buildDailySummarySentence(
            boolean hasActiveHousehold,
            int overdueTasks,
            int tasksDueToday,
            int completedToday,
            int pendingFinancialConfirmations,
            int pendingRequests,
            boolean hasTaskTomorrow,
            boolean formerMemberWithObligations
    ) {
        if (formerMemberWithObligations) {
            return "You have unresolved financial balances from a previous household.";
        }

        if (overdueTasks > 0 && pendingFinancialConfirmations > 0) {
            return "You have " + countPhrase(overdueTasks, "overdue task", "overdue tasks")
                    + " and " + countPhrase(pendingFinancialConfirmations, "payment", "payments")
                    + " awaiting your confirmation.";
        }

        if (tasksDueToday > 0 && pendingFinancialConfirmations > 0) {
            return "You have " + countPhrase(tasksDueToday, "task", "tasks")
                    + " due today and " + countPhrase(pendingFinancialConfirmations, "payment", "payments")
                    + " awaiting your confirmation.";
        }

        if (tasksDueToday > 0 && pendingRequests > 0) {
            return "You have " + countPhrase(tasksDueToday, "task", "tasks")
                    + " due today and " + countPhrase(pendingRequests, "pending request", "pending requests") + ".";
        }

        if (overdueTasks > 0 && pendingRequests > 0) {
            return "You have " + countPhrase(overdueTasks, "overdue task", "overdue tasks")
                    + " and " + countPhrase(pendingRequests, "pending request", "pending requests") + ".";
        }

        if (pendingFinancialConfirmations == 1 && overdueTasks == 0 && tasksDueToday == 0 && pendingRequests == 0) {
            return "One payment is waiting for your confirmation.";
        }

        if (pendingFinancialConfirmations > 1 && overdueTasks == 0 && tasksDueToday == 0 && pendingRequests == 0) {
            return pendingFinancialConfirmations + " payments are waiting for your confirmation.";
        }

        if (overdueTasks > 0) {
            return "You have " + countPhrase(overdueTasks, "overdue task", "overdue tasks") + " to catch up on.";
        }

        if (tasksDueToday > 0) {
            return "You have " + countPhrase(tasksDueToday, "task", "tasks") + " due today.";
        }

        if (pendingRequests > 0) {
            return "You have " + countPhrase(pendingRequests, "pending request", "pending requests") + " waiting for your response.";
        }

        if (hasActiveHousehold && completedToday > 0) {
            return "You have completed all your tasks for today.";
        }

        if (hasActiveHousehold && hasTaskTomorrow) {
            return "Your next household responsibility is tomorrow.";
        }

        return "You're all caught up for today.";
    }

    private String countPhrase(int count, String singular, String plural) {
        return count == 1 ? "1 " + singular : count + " " + plural;
    }

    public String recurrenceLabel(RecurrenceType type) {
        if (type == null) return "One-time responsibility";
        return switch (type) {
            case DAILY -> "Daily responsibility";
            case WEEKLY -> "Weekly responsibility";
            case MONTHLY -> "Monthly responsibility";
            case CUSTOM -> "Recurring responsibility";
            default -> "One-time responsibility";
        };
    }

    public PlannerTaskResponseDTO toPlannerTask(TaskResponseDTO t, ZoneId householdZone) {
        boolean completed = t.getStatus() == TaskStatus.COMPLETED;
        boolean projected = t.isProjected();
        String timeLabel = t.getDueAt() != null ? t.getDueAt().atZone(householdZone).toLocalTime().format(TIME_FMT) : "Anytime";
        String key = t.getId() != null
                ? "task:" + t.getId()
                : "proj:" + t.getScheduleId() + ":" + (t.getScheduledOccurrenceAt() != null ? t.getScheduledOccurrenceAt().getEpochSecond() : 0);

        return PlannerTaskResponseDTO.builder()
                .id(t.getId())
                .key(key)
                .title(t.getTitle())
                .category(t.getCategory())
                .categoryLabel(t.getCategoryLabel())
                .priority(t.getPriority())
                .status(t.getStatus())
                .dueAt(t.getDueAt())
                .dueTimeLabel(timeLabel)
                .overdue(!projected && t.isOverdue())
                .completed(!projected && completed)
                .recurring(t.isRecurring())
                .recurrenceType(t.getRecurrenceType())
                .recurrenceLabel(t.isRecurring() ? recurrenceLabel(t.getRecurrenceType()) : null)
                .projected(projected)
                .scheduleId(t.getScheduleId())
                .canComplete(!projected && !completed && t.getStatus() != TaskStatus.CANCELLED)
                .canReopen(!projected && completed)
                .hasPendingSwap(t.isHasPendingSwap())
                .build();
    }
}
