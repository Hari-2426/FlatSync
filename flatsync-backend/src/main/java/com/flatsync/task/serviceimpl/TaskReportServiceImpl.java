package com.flatsync.task.serviceimpl;

import com.flatsync.household.entity.HouseholdMember;
import com.flatsync.household.enums.MembershipStatus;
import com.flatsync.household.repository.HouseholdMemberRepository;
import com.flatsync.profile.entity.UserProfile;
import com.flatsync.profile.repository.UserProfileRepository;
import com.flatsync.task.constants.TaskConstants;
import com.flatsync.task.entity.HouseholdTask;
import com.flatsync.task.entity.TaskAssignment;
import com.flatsync.task.enums.TaskCategory;
import com.flatsync.task.enums.TaskStatus;
import com.flatsync.task.repository.HouseholdTaskRepository;
import com.flatsync.task.repository.TaskAssignmentRepository;
import com.flatsync.task.responsedtos.TaskReportResponseDTO;
import com.flatsync.task.service.TaskReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TaskReportServiceImpl implements TaskReportService {

    private final HouseholdMemberRepository memberRepository;
    private final HouseholdTaskRepository taskRepository;
    private final TaskAssignmentRepository assignmentRepository;
    private final UserProfileRepository userProfileRepository;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public TaskReportResponseDTO getSummaryReport(UUID userId, String period) {
        HouseholdMember me = memberRepository.findActiveByUserId(userId).orElse(null);
        String normPeriod = normalizePeriod(period);
        if (me == null) {
            return TaskReportResponseDTO.builder()
                    .period(normPeriod)
                    .members(List.of())
                    .categories(List.of())
                    .build();
        }
        return compute(me.getHousehold().getId(), normPeriod);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TaskReportResponseDTO.MemberContributionDTO> getMemberContributions(UUID userId, String period) {
        return getSummaryReport(userId, period).getMembers();
    }

    @Override
    @Transactional(readOnly = true)
    public List<TaskReportResponseDTO.CategoryDistributionDTO> getCategoryDistribution(UUID userId, String period) {
        return getSummaryReport(userId, period).getCategories();
    }

    private TaskReportResponseDTO compute(UUID householdId, String period) {
        Instant now = clock.instant();
        ZoneId zone = ZoneId.of(TaskConstants.DEFAULT_TIMEZONE);
        LocalDate today = now.atZone(zone).toLocalDate();

        LocalDate startDate;
        LocalDate endDateExclusive;
        switch (period) {
            case "THIS_WEEK" -> {
                startDate = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
                endDateExclusive = startDate.plusDays(7);
            }
            case "LAST_MONTH" -> {
                YearMonth last = YearMonth.from(today).minusMonths(1);
                startDate = last.atDay(1);
                endDateExclusive = last.plusMonths(1).atDay(1);
            }
            default -> {
                YearMonth cur = YearMonth.from(today);
                startDate = cur.atDay(1);
                endDateExclusive = cur.plusMonths(1).atDay(1);
            }
        }
        Instant from = startDate.atStartOfDay(zone).toInstant();
        Instant to = endDateExclusive.atStartOfDay(zone).toInstant();

        List<HouseholdTask> tasks = taskRepository.findByHouseholdIdAndDueBetween(householdId, from, to).stream()
                .filter(t -> t.getStatus() != TaskStatus.CANCELLED)
                .toList();
        Map<UUID, TaskAssignment> assignMap = new HashMap<>();
        if (!tasks.isEmpty()) {
            assignmentRepository.findActiveByTaskIdInWithUser(tasks.stream().map(HouseholdTask::getId).toList())
                    .forEach(a -> assignMap.put(a.getTask().getId(), a));
        }

        // Seed active members so members with 0 tasks still appear cleanly
        Map<UUID, MemberAcc> accByUser = new LinkedHashMap<>();
        List<UUID> activeUserIds = new ArrayList<>();
        for (HouseholdMember m : memberRepository.findActiveByHouseholdIdWithUser(householdId)) {
            UUID uid = m.getUser().getId();
            activeUserIds.add(uid);
            accByUser.put(uid, new MemberAcc(uid, m.getUser().getFullName(), true));
        }

        long eligibleTotal = 0, completed = 0, pending = 0, overdue = 0, future = 0, onTime = 0;
        Map<TaskCategory, long[]> catCounts = new EnumMap<>(TaskCategory.class);

        for (HouseholdTask t : tasks) {
            boolean isCompleted = t.getStatus() == TaskStatus.COMPLETED;
            boolean isFuture = !isCompleted && t.getDueAt() != null && t.getDueAt().isAfter(now);
            boolean isOverdue = !isCompleted && t.getDueAt() != null && t.getDueAt().isBefore(now);
            boolean isOnTime = isCompleted && (t.getDueAt() == null || (t.getCompletedAt() != null && !t.getCompletedAt().isAfter(t.getDueAt())));

            if (isFuture) {
                future++;
            } else {
                eligibleTotal++;
                if (isCompleted) {
                    completed++;
                    if (isOnTime) onTime++;
                } else {
                    pending++;
                    if (isOverdue) overdue++;
                }
            }

            long[] cc = catCounts.computeIfAbsent(t.getCategory(), k -> new long[2]);
            cc[0]++;
            if (isCompleted) cc[1]++;

            TaskAssignment a = assignMap.get(t.getId());
            if (a != null && a.getMembership() != null) {
                UUID uid = a.getMembership().getUser().getId();
                boolean isActive = a.getMembership().getMembershipStatus() == MembershipStatus.ACTIVE;
                MemberAcc acc = accByUser.computeIfAbsent(uid, k -> new MemberAcc(uid, a.getMembership().getUser().getFullName(), isActive));
                if (!isFuture) {
                    acc.assignedTotal++;
                    if (isCompleted) {
                        acc.completedCount++;
                        if (isOnTime) acc.completedOnTime++;
                    } else if (isOverdue) {
                        acc.overdueCount++;
                    }
                }
            }
        }

        Map<UUID, String> avatars = new HashMap<>();
        List<UUID> allUids = new ArrayList<>(accByUser.keySet());
        if (!allUids.isEmpty()) {
            for (UserProfile p : userProfileRepository.findAllByUserIdInWithUser(allUids)) {
                if (p.getProfileImageKey() != null && !p.getProfileImageKey().isBlank()) {
                    avatars.put(p.getUser().getId(), "/api/v1/files/avatars/" + p.getProfileImageKey());
                }
            }
        }

        List<TaskReportResponseDTO.MemberContributionDTO> members = accByUser.values().stream()
                .map(acc -> TaskReportResponseDTO.MemberContributionDTO.builder()
                        .userId(acc.userId)
                        .displayName(acc.displayName)
                        .avatarUrl(avatars.get(acc.userId))
                        .activeMember(acc.activeMember)
                        .assignedTotal(acc.assignedTotal)
                        .completedCount(acc.completedCount)
                        .completedOnTime(acc.completedOnTime)
                        .overdueCount(acc.overdueCount)
                        .completionPercentage(acc.assignedTotal > 0 ? (int) Math.round((acc.completedCount * 100.0) / acc.assignedTotal) : 0)
                        .build())
                .sorted(Comparator.comparing(TaskReportResponseDTO.MemberContributionDTO::getDisplayName))
                .toList();

        List<TaskReportResponseDTO.CategoryDistributionDTO> categories = catCounts.entrySet().stream()
                .map(e -> TaskReportResponseDTO.CategoryDistributionDTO.builder()
                        .category(e.getKey().name())
                        .label(e.getKey().getLabel())
                        .totalCount(e.getValue()[0])
                        .completedCount(e.getValue()[1])
                        .build())
                .sorted(Comparator.comparingLong(TaskReportResponseDTO.CategoryDistributionDTO::getTotalCount).reversed())
                .toList();

        int pct = eligibleTotal > 0 ? (int) Math.round((completed * 100.0) / eligibleTotal) : 0;
        return TaskReportResponseDTO.builder()
                .period(period)
                .totalTasks(eligibleTotal)
                .completedTasks(completed)
                .pendingTasks(pending)
                .overdueTasks(overdue)
                .futureTasks(future)
                .completedOnTime(onTime)
                .completionPercentage(pct)
                .members(members)
                .categories(categories)
                .build();
    }

    private String normalizePeriod(String period) {
        if (period == null) return "THIS_MONTH";
        return switch (period.trim().toUpperCase(Locale.ROOT)) {
            case "THIS_WEEK" -> "THIS_WEEK";
            case "LAST_MONTH" -> "LAST_MONTH";
            default -> "THIS_MONTH";
        };
    }

    private static class MemberAcc {
        final UUID userId;
        final String displayName;
        final boolean activeMember;
        long assignedTotal;
        long completedCount;
        long completedOnTime;
        long overdueCount;

        MemberAcc(UUID userId, String displayName, boolean activeMember) {
            this.userId = userId;
            this.displayName = displayName;
            this.activeMember = activeMember;
        }
    }
}
