package com.flatsync.dashboard.serviceimpl;

import com.flatsync.dashboard.constants.DashboardConstants;
import com.flatsync.dashboard.mapper.DashboardMapper;
import com.flatsync.dashboard.responsedtos.PlannerDayResponseDTO;
import com.flatsync.dashboard.responsedtos.PlannerTaskResponseDTO;
import com.flatsync.dashboard.responsedtos.WeeklyPlannerResponseDTO;
import com.flatsync.dashboard.service.DashboardPlannerService;
import com.flatsync.dashboard.validator.DashboardValidator;
import com.flatsync.household.entity.HouseholdMember;
import com.flatsync.household.repository.HouseholdMemberRepository;
import com.flatsync.task.responsedtos.TaskResponseDTO;
import com.flatsync.task.service.TaskService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DashboardPlannerServiceImpl implements DashboardPlannerService {

    private static final DateTimeFormatter FULL_DATE_FMT = DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.ENGLISH);
    private static final DateTimeFormatter WEEK_FMT = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH);

    private final HouseholdMemberRepository memberRepository;
    private final TaskService taskService;
    private final DashboardValidator validator;
    private final DashboardMapper mapper;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public WeeklyPlannerResponseDTO getWeeklyPlanner(UUID userId, LocalDate requestedWeekStart) {
        ZoneId hhZone = ZoneId.of(DashboardConstants.DEFAULT_TIMEZONE);
        LocalDate today = clock.instant().atZone(hhZone).toLocalDate();
        LocalDate weekStart = validator.normalizeWeekStart(requestedWeekStart, hhZone, today);
        LocalDate weekEnd = weekStart.plusDays(6);

        HouseholdMember active = memberRepository.findActiveByUserId(userId).orElse(null);
        if (active == null) {
            return WeeklyPlannerResponseDTO.builder()
                    .available(false)
                    .timezone(hhZone.getId())
                    .today(today)
                    .weekStart(weekStart)
                    .weekEnd(weekEnd)
                    .weekLabel(formatWeekLabel(weekStart, weekEnd))
                    .days(List.of())
                    .build();
        }

        Instant fromInstant = weekStart.atStartOfDay(hhZone).toInstant();
        Instant toInstant = weekEnd.plusDays(1).atStartOfDay(hhZone).toInstant();

        // Reuse existing Feature 12 calendar projection & materialized tasks (assigned to me only)
        List<TaskResponseDTO> rawTasks = taskService.getCalendarTasks(userId, fromInstant, toInstant, null, null, true);

        Map<LocalDate, List<PlannerTaskResponseDTO>> byDate = new LinkedHashMap<>();
        for (int i = 0; i < 7; i++) {
            byDate.put(weekStart.plusDays(i), new ArrayList<>());
        }

        for (TaskResponseDTO t : rawTasks) {
            if (t.getDueAt() == null) continue;
            LocalDate d = t.getDueAt().atZone(hhZone).toLocalDate();
            List<PlannerTaskResponseDTO> bucket = byDate.get(d);
            if (bucket != null) {
                bucket.add(mapper.toPlannerTask(t, hhZone));
            }
        }

        List<PlannerDayResponseDTO> days = new ArrayList<>();
        for (Map.Entry<LocalDate, List<PlannerTaskResponseDTO>> entry : byDate.entrySet()) {
            LocalDate d = entry.getKey();
            List<PlannerTaskResponseDTO> dayTasks = entry.getValue();
            dayTasks.sort(Comparator
                    .comparing(PlannerTaskResponseDTO::isCompleted)
                    .thenComparing(PlannerTaskResponseDTO::getDueAt, Comparator.nullsLast(Comparator.naturalOrder())));

            int total = dayTasks.size();
            int completed = (int) dayTasks.stream().filter(PlannerTaskResponseDTO::isCompleted).count();
            int pending = (int) dayTasks.stream().filter(t -> !t.isCompleted()).count();
            int overdue = (int) dayTasks.stream().filter(PlannerTaskResponseDTO::isOverdue).count();

            days.add(PlannerDayResponseDTO.builder()
                    .date(d)
                    .dayAbbreviation(d.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.ENGLISH))
                    .fullDateLabel(d.format(FULL_DATE_FMT))
                    .dayNumber(d.getDayOfMonth())
                    .today(d.equals(today))
                    .totalCount(total)
                    .completedCount(completed)
                    .pendingCount(pending)
                    .overdueCount(overdue)
                    .allCompleted(total > 0 && pending == 0 && !dayTasks.stream().allMatch(PlannerTaskResponseDTO::isProjected))
                    .hasPending(pending > 0)
                    .hasOverdue(overdue > 0)
                    .tasks(dayTasks)
                    .build());
        }

        return WeeklyPlannerResponseDTO.builder()
                .available(true)
                .timezone(hhZone.getId())
                .today(today)
                .weekStart(weekStart)
                .weekEnd(weekEnd)
                .weekLabel(formatWeekLabel(weekStart, weekEnd))
                .days(days)
                .build();
    }

    private String formatWeekLabel(LocalDate start, LocalDate end) {
        if (start.getMonth() == end.getMonth() && start.getYear() == end.getYear()) {
            return start.getDayOfMonth() + "–" + end.format(WEEK_FMT) + " " + end.getYear();
        }
        return start.format(WEEK_FMT) + " – " + end.format(WEEK_FMT) + " " + end.getYear();
    }
}
