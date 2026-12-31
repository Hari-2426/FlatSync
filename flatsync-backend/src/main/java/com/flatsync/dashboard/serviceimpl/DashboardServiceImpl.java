package com.flatsync.dashboard.serviceimpl;

import com.flatsync.dashboard.constants.DashboardConstants;
import com.flatsync.dashboard.enums.AttentionPriority;
import com.flatsync.dashboard.enums.AttentionType;
import com.flatsync.dashboard.mapper.DashboardMapper;
import com.flatsync.dashboard.responsedtos.AttentionItemResponseDTO;
import com.flatsync.dashboard.responsedtos.AttentionSummaryResponseDTO;
import com.flatsync.dashboard.responsedtos.DailySummaryResponseDTO;
import com.flatsync.dashboard.responsedtos.DashboardResponseDTO;
import com.flatsync.dashboard.responsedtos.FinancialOverviewResponseDTO;
import com.flatsync.dashboard.responsedtos.WeeklyPlannerResponseDTO;
import com.flatsync.dashboard.service.DashboardAttentionService;
import com.flatsync.dashboard.service.DashboardFinancialService;
import com.flatsync.dashboard.service.DashboardPlannerService;
import com.flatsync.dashboard.service.DashboardService;
import com.flatsync.dashboard.validator.DashboardValidator;
import com.flatsync.household.entity.HouseholdMember;
import com.flatsync.household.enums.HouseholdRole;
import com.flatsync.household.repository.HouseholdMemberRepository;
import com.flatsync.profile.entity.UserProfile;
import com.flatsync.profile.repository.UserProfileRepository;
import com.flatsync.task.responsedtos.TaskResponseDTO;
import com.flatsync.task.service.TaskService;
import com.flatsync.user.entity.User;
import com.flatsync.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DashboardServiceImpl implements DashboardService {

    private static final DateTimeFormatter LONG_DATE_FMT =
            DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.ENGLISH);

    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;
    private final HouseholdMemberRepository memberRepository;
    private final DashboardAttentionService attentionService;
    private final DashboardFinancialService financialService;
    private final DashboardPlannerService plannerService;
    private final TaskService taskService;
    private final DashboardValidator validator;
    private final DashboardMapper mapper;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public DashboardResponseDTO getDashboard(
            UUID userId,
            Integer months,
            String scope,
            LocalDate weekStart,
            String timezone
    ) {
        int safeMonths = validator.validateMonths(months);
        String safeScope = validator.validateScope(scope);

        List<AttentionItemResponseDTO> allAttention = attentionService.collectAllItems(userId);
        AttentionSummaryResponseDTO attentionSummary = buildAttentionPage(allAttention, 0, DashboardConstants.DEFAULT_ATTENTION_PAGE_SIZE);
        FinancialOverviewResponseDTO financial = financialService.getFinancialOverview(userId, safeMonths, safeScope);
        WeeklyPlannerResponseDTO planner = plannerService.getWeeklyPlanner(userId, weekStart);
        DailySummaryResponseDTO summary = buildDailySummary(userId, timezone, allAttention, financial, planner);

        return DashboardResponseDTO.builder()
                .summary(summary)
                .attention(attentionSummary)
                .financial(financial)
                .planner(planner)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public DailySummaryResponseDTO getDailySummary(UUID userId, String timezone) {
        List<AttentionItemResponseDTO> allAttention = attentionService.collectAllItems(userId);
        FinancialOverviewResponseDTO financial = financialService.getFinancialOverview(
                userId, DashboardConstants.DEFAULT_FINANCIAL_MONTHS, DashboardConstants.SCOPE_PERSONAL);
        WeeklyPlannerResponseDTO planner = plannerService.getWeeklyPlanner(userId, null);
        return buildDailySummary(userId, timezone, allAttention, financial, planner);
    }

    private DailySummaryResponseDTO buildDailySummary(
            UUID userId,
            String timezone,
            List<AttentionItemResponseDTO> allAttention,
            FinancialOverviewResponseDTO financial,
            WeeklyPlannerResponseDTO planner
    ) {
        Instant now = clock.instant();
        ZoneId userZone = validator.resolveSafeZone(timezone);
        ZoneId hhZone = ZoneId.of(DashboardConstants.DEFAULT_TIMEZONE);
        ZonedDateTime userNow = now.atZone(userZone);
        LocalDate hhToday = now.atZone(hhZone).toLocalDate();

        User user = userRepository.findById(userId).orElse(null);
        UserProfile profile = userProfileRepository.findByUserId(userId).orElse(null);
        HouseholdMember active = memberRepository.findActiveByUserId(userId).orElse(null);

        String displayName = user != null && user.getFullName() != null ? user.getFullName().trim() : "Member";
        String firstName = mapper.extractFirstName(displayName);

        // Actual residence ONLY (household locality/city or profile currentCity) — never temporary discovery search location
        String locationLabel = null;
        String locationSource = "NONE";
        if (active != null) {
            String loc = active.getHousehold().getLocality();
            String city = active.getHousehold().getCity();
            if (loc != null && !loc.isBlank() && city != null && !city.isBlank()) {
                locationLabel = loc.trim() + ", " + city.trim();
                locationSource = "HOUSEHOLD";
            } else if (city != null && !city.isBlank()) {
                locationLabel = city.trim();
                locationSource = "HOUSEHOLD";
            }
        }
        if (locationLabel == null && profile != null && profile.getCurrentCity() != null && !profile.getCurrentCity().isBlank()) {
            locationLabel = profile.getCurrentCity().trim();
            locationSource = "PROFILE";
        }

        int overdueTasks = 0;
        int tasksDueToday = 0;
        int pendingFin = 0;
        int pendingReqs = 0;
        for (AttentionItemResponseDTO item : allAttention) {
            if (item.getType() == AttentionType.OVERDUE_TASK) overdueTasks++;
            else if (item.getType() == AttentionType.TASK_DUE_TODAY) tasksDueToday++;
            else if (item.getPriority() == AttentionPriority.FINANCIAL_CONFIRMATION) pendingFin++;
            else if (item.getPriority() == AttentionPriority.TIME_SENSITIVE_REQUEST
                    || item.getType() == AttentionType.CONNECTION_REQUEST) pendingReqs++;
        }

        int completedToday = 0;
        boolean hasTaskTomorrow = false;
        if (active != null) {
            if (planner != null && planner.getDays() != null) {
                LocalDate tomorrow = hhToday.plusDays(1);
                for (var day : planner.getDays()) {
                    if (hhToday.equals(day.getDate())) {
                        completedToday = day.getCompletedCount();
                    }
                    if (tomorrow.equals(day.getDate()) && day.getPendingCount() > 0) {
                        hasTaskTomorrow = true;
                    }
                }
            }
            if (!hasTaskTomorrow) {
                try {
                    LocalDate tomorrow = hhToday.plusDays(1);
                    List<TaskResponseDTO> tmrw = taskService.getCalendarTasks(
                            userId,
                            tomorrow.atStartOfDay(hhZone).toInstant(),
                            tomorrow.plusDays(1).atStartOfDay(hhZone).toInstant(),
                            null, null, true);
                    hasTaskTomorrow = tmrw.stream().anyMatch(t -> t.getStatus() != com.flatsync.task.enums.TaskStatus.COMPLETED);
                } catch (Exception ignored) {
                    // Non-fatal fallback
                }
            }
        }

        boolean formerWithObligations = financial != null && financial.isRestrictedFormerMember();
        String summaryText = mapper.buildDailySummarySentence(
                active != null,
                overdueTasks,
                tasksDueToday,
                completedToday,
                pendingFin,
                pendingReqs,
                hasTaskTomorrow,
                formerWithObligations
        );

        return DailySummaryResponseDTO.builder()
                .greeting(mapper.resolveGreeting(userNow.toLocalTime()))
                .displayName(displayName)
                .firstName(firstName)
                .formattedDate(userNow.toLocalDate().format(LONG_DATE_FMT))
                .isoDate(userNow.toLocalDate().toString())
                .locationLabel(locationLabel)
                .locationSource(locationSource)
                .timezone(userZone.getId())
                .householdTimezone(hhZone.getId())
                .summaryText(summaryText)
                .hasActiveHousehold(active != null)
                .isHouseholdAdmin(active != null && active.getRole() == HouseholdRole.ADMIN)
                .householdId(active != null ? active.getHousehold().getId() : null)
                .householdName(active != null ? active.getHousehold().getName() : null)
                .formerMemberWithPendingObligations(formerWithObligations)
                .tasksDueToday(tasksDueToday)
                .overdueTasks(overdueTasks)
                .pendingFinancialConfirmations(pendingFin)
                .pendingRequests(pendingReqs)
                .totalAttentionCount(allAttention.size())
                .generatedAt(now)
                .build();
    }

    private AttentionSummaryResponseDTO buildAttentionPage(List<AttentionItemResponseDTO> all, int page, int size) {
        java.util.Map<String, Integer> catCounts = new java.util.LinkedHashMap<>();
        catCounts.put("ALL", all.size());
        for (AttentionItemResponseDTO item : all) {
            catCounts.merge(item.getCategory(), 1, Integer::sum);
        }
        int total = all.size();
        int toIdx = Math.min(size, total);
        return AttentionSummaryResponseDTO.builder()
                .totalCount(total)
                .page(page)
                .size(size)
                .hasMore(toIdx < total)
                .remainingCount(Math.max(0, total - toIdx))
                .categoryCounts(catCounts)
                .items(all.subList(0, toIdx))
                .build();
    }
}
