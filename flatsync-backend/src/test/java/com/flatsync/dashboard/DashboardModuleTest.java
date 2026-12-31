package com.flatsync.dashboard;

import com.flatsync.balance.responsedtos.BalanceResponseDTO;
import com.flatsync.balance.service.BalanceService;
import com.flatsync.dashboard.enums.AttentionPriority;
import com.flatsync.dashboard.enums.AttentionType;
import com.flatsync.dashboard.exception.DashboardValidationException;
import com.flatsync.dashboard.mapper.DashboardMapper;
import com.flatsync.dashboard.responsedtos.FinancialOverviewResponseDTO;
import com.flatsync.dashboard.responsedtos.WeeklyPlannerResponseDTO;
import com.flatsync.dashboard.serviceimpl.DashboardFinancialServiceImpl;
import com.flatsync.dashboard.serviceimpl.DashboardPlannerServiceImpl;
import com.flatsync.dashboard.validator.DashboardValidator;
import com.flatsync.expense.entity.Expense;
import com.flatsync.expense.entity.ExpenseSplit;
import com.flatsync.expense.enums.ExpenseStatus;
import com.flatsync.expense.repository.ExpenseRepository;
import com.flatsync.expense.repository.ExpenseSplitRepository;
import com.flatsync.household.entity.Household;
import com.flatsync.household.entity.HouseholdMember;
import com.flatsync.household.enums.HouseholdRole;
import com.flatsync.household.enums.MembershipStatus;
import com.flatsync.household.repository.HouseholdMemberRepository;
import com.flatsync.task.enums.TaskCategory;
import com.flatsync.task.enums.TaskPriority;
import com.flatsync.task.enums.TaskStatus;
import com.flatsync.task.responsedtos.TaskResponseDTO;
import com.flatsync.task.service.TaskService;
import com.flatsync.user.entity.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DashboardModuleTest {

    @Mock private HouseholdMemberRepository memberRepository;
    @Mock private BalanceService balanceService;
    @Mock private ExpenseRepository expenseRepository;
    @Mock private ExpenseSplitRepository splitRepository;
    @Mock private TaskService taskService;

    private final DashboardMapper mapper = new DashboardMapper();
    private final DashboardValidator validator = new DashboardValidator();

    @Test
    void resolveGreeting_coversAllFourTimeRanges() {
        assertThat(mapper.resolveGreeting(LocalTime.of(5, 0))).isEqualTo("Good morning");
        assertThat(mapper.resolveGreeting(LocalTime.of(11, 59))).isEqualTo("Good morning");
        assertThat(mapper.resolveGreeting(LocalTime.of(12, 0))).isEqualTo("Good afternoon");
        assertThat(mapper.resolveGreeting(LocalTime.of(16, 59))).isEqualTo("Good afternoon");
        assertThat(mapper.resolveGreeting(LocalTime.of(17, 0))).isEqualTo("Good evening");
        assertThat(mapper.resolveGreeting(LocalTime.of(21, 59))).isEqualTo("Good evening");
        assertThat(mapper.resolveGreeting(LocalTime.of(22, 0))).isEqualTo("Hello");
        assertThat(mapper.resolveGreeting(LocalTime.of(4, 59))).isEqualTo("Hello");
    }

    @Test
    void summarySentence_handlesSingularPluralAndAllStates() {
        assertThat(mapper.buildDailySummarySentence(true, 0, 2, 0, 1, 0, false, false))
                .isEqualTo("You have 2 tasks due today and 1 payment awaiting your confirmation.");
        assertThat(mapper.buildDailySummarySentence(true, 0, 0, 0, 1, 0, false, false))
                .isEqualTo("One payment is waiting for your confirmation.");
        assertThat(mapper.buildDailySummarySentence(true, 0, 0, 2, 0, 0, false, false))
                .isEqualTo("You have completed all your tasks for today.");
        assertThat(mapper.buildDailySummarySentence(true, 0, 0, 0, 0, 0, true, false))
                .isEqualTo("Your next household responsibility is tomorrow.");
        assertThat(mapper.buildDailySummarySentence(false, 0, 0, 0, 0, 0, false, false))
                .isEqualTo("You're all caught up for today.");
        assertThat(mapper.buildDailySummarySentence(false, 0, 0, 0, 0, 0, false, true))
                .isEqualTo("You have unresolved financial balances from a previous household.");
    }

    @Test
    void validator_acceptsSupportedRangesAndRejectsInvalidOnes() {
        assertThat(validator.validateMonths(null)).isEqualTo(6);
        assertThat(validator.validateMonths(3)).isEqualTo(3);
        assertThat(validator.validateMonths(6)).isEqualTo(6);
        assertThat(validator.validateMonths(12)).isEqualTo(12);
        assertThatThrownBy(() -> validator.validateMonths(9)).isInstanceOf(DashboardValidationException.class);
        assertThatThrownBy(() -> validator.validateScope("INVALID")).isInstanceOf(DashboardValidationException.class);
        assertThat(validator.normalizeWeekStart(LocalDate.of(2026, 12, 30), ZoneId.of("Asia/Kolkata"), LocalDate.of(2026, 12, 30)))
                .isEqualTo(LocalDate.of(2026, 12, 28));
    }

    @Test
    void financialOverview_usesAllocatedPersonalSharesAndMtdComparisonAndMarksBeforeJoined() {
        Instant fixed = LocalDate.of(2026, 12, 15).atTime(10, 0).atZone(ZoneId.of("Asia/Kolkata")).toInstant();
        Clock clock = Clock.fixed(fixed, ZoneId.of("Asia/Kolkata"));
        DashboardFinancialServiceImpl service = new DashboardFinancialServiceImpl(
                memberRepository, balanceService, expenseRepository, splitRepository, clock
        );

        UUID userId = UUID.randomUUID();
        UUID hid = UUID.randomUUID();
        User me = new User();
        ReflectionTestUtils.setField(me, "id", userId);
        Household hh = Household.builder().id(hid).name("Sunrise Flat").build();
        HouseholdMember hm = HouseholdMember.builder()
                .id(UUID.randomUUID())
                .household(hh)
                .user(me)
                .role(HouseholdRole.ADMIN)
                .membershipStatus(MembershipStatus.ACTIVE)
                .joinedAt(LocalDate.of(2026, 11, 1).atStartOfDay(ZoneId.of("Asia/Kolkata")).toInstant())
                .build();

        UUID expNovId = UUID.randomUUID();
        UUID expDecId = UUID.randomUUID();
        // Paid ₹3000 in Nov (my share ₹1000) and ₹6000 in Dec 10 (my share ₹1500)
        Expense expNov = Expense.builder().id(expNovId).household(hh).totalAmount(new BigDecimal("3000.00"))
                .expenseDate(LocalDate.of(2026, 11, 10)).status(ExpenseStatus.POSTED).build();
        Expense expDec = Expense.builder().id(expDecId).household(hh).totalAmount(new BigDecimal("6000.00"))
                .expenseDate(LocalDate.of(2026, 12, 10)).status(ExpenseStatus.POSTED).build();
        // Late Nov expense (Nov 25) should be excluded from Dec 1-15 MTD comparison!
        UUID expLateNovId = UUID.randomUUID();
        Expense expLateNov = Expense.builder().id(expLateNovId).household(hh).totalAmount(new BigDecimal("9000.00"))
                .expenseDate(LocalDate.of(2026, 11, 25)).status(ExpenseStatus.POSTED).build();

        when(memberRepository.findActiveByUserId(userId)).thenReturn(Optional.of(hm));
        when(balanceService.getHouseholdBalances(hid, userId)).thenReturn(
                BalanceResponseDTO.builder()
                        .myNetBalance(new BigDecimal("2750.00"))
                        .myPendingSent(BigDecimal.ZERO)
                        .myPendingReceived(BigDecimal.ZERO)
                        .build()
        );
        when(expenseRepository.findByHouseholdAndStatusAndDateBetween(eq(hid), eq(ExpenseStatus.POSTED), any(), any()))
                .thenReturn(List.of(expNov, expLateNov, expDec));
        when(splitRepository.findByExpenseIdInWithMember(any())).thenReturn(List.of(
                ExpenseSplit.builder().expense(expNov).member(me).shareAmount(new BigDecimal("1000.00")).build(),
                ExpenseSplit.builder().expense(expLateNov).member(me).shareAmount(new BigDecimal("3000.00")).build(),
                ExpenseSplit.builder().expense(expDec).member(me).shareAmount(new BigDecimal("1500.00")).build()
        ));

        FinancialOverviewResponseDTO personal = service.getFinancialOverview(userId, 3, "PERSONAL");
        assertThat(personal.isAvailable()).isTrue();
        assertThat(personal.getBalanceState()).isEqualTo("OWED");
        assertThat(personal.getNetBalance()).isEqualByComparingTo("2750.00");
        assertThat(personal.getMySpendingThisMonth()).isEqualByComparingTo("1500.00"); // share, NOT 6000 paid
        assertThat(personal.isMtdComparison()).isTrue();
        assertThat(personal.getPreviousPeriodSpending()).isEqualByComparingTo("1000.00"); // excludes Nov 25!
        assertThat(personal.getChangePercent()).isEqualByComparingTo("50.00");
        assertThat(personal.getMonthly()).hasSize(3);
        assertThat(personal.getMonthly().get(0).isBeforeJoined()).isTrue(); // Oct 2026 < Nov 2026
        assertThat(personal.getMonthly().get(1).isBeforeJoined()).isFalse(); // Nov 2026
        assertThat(personal.getMonthly().get(2).isPartialMonth()).isTrue(); // Dec 2026

        FinancialOverviewResponseDTO hhView = service.getFinancialOverview(userId, 3, "HOUSEHOLD");
        assertThat(hhView.getScopeSpendingThisMonth()).isEqualByComparingTo("6000.00");
        assertThat(hhView.getPreviousPeriodSpending()).isEqualByComparingTo("3000.00");
        assertThat(hhView.getChangePercent()).isEqualByComparingTo("100.00");
    }

    @Test
    void financialOverview_formerMemberWithBalanceGetsRestrictedResponseOnly() {
        Instant fixed = LocalDate.of(2026, 12, 30).atTime(10, 0).atZone(ZoneId.of("Asia/Kolkata")).toInstant();
        Clock clock = Clock.fixed(fixed, ZoneId.of("Asia/Kolkata"));
        DashboardFinancialServiceImpl service = new DashboardFinancialServiceImpl(
                memberRepository, balanceService, expenseRepository, splitRepository, clock
        );

        UUID userId = UUID.randomUUID();
        UUID formerHid = UUID.randomUUID();
        Household hh = Household.builder().id(formerHid).name("Old Flat").build();
        HouseholdMember former = HouseholdMember.builder().id(UUID.randomUUID()).household(hh)
                .membershipStatus(MembershipStatus.LEFT).build();

        when(memberRepository.findActiveByUserId(userId)).thenReturn(Optional.empty());
        when(memberRepository.findFormerMembershipsByUserId(userId)).thenReturn(List.of(former));
        when(balanceService.getMemberNetBalance(formerHid, userId)).thenReturn(new BigDecimal("-500.00"));

        FinancialOverviewResponseDTO res = service.getFinancialOverview(userId, 6, "HOUSEHOLD");
        assertThat(res.isAvailable()).isTrue();
        assertThat(res.isRestrictedFormerMember()).isTrue();
        assertThat(res.getBalanceState()).isEqualTo("OWES");
        assertThat(res.getNetBalance()).isEqualByComparingTo("-500.00");
        assertThat(res.getMonthly()).isEmpty();
    }

    @Test
    void weeklyPlanner_returnsSevenDaysAndMarksProjectedTasksNonCompletable() {
        Instant fixed = LocalDate.of(2026, 12, 30).atTime(10, 0).atZone(ZoneId.of("Asia/Kolkata")).toInstant();
        Clock clock = Clock.fixed(fixed, ZoneId.of("Asia/Kolkata"));
        DashboardPlannerServiceImpl service = new DashboardPlannerServiceImpl(
                memberRepository, taskService, validator, mapper, clock
        );

        UUID userId = UUID.randomUUID();
        UUID hid = UUID.randomUUID();
        HouseholdMember active = HouseholdMember.builder()
                .household(Household.builder().id(hid).name("Flat").build())
                .role(HouseholdRole.MEMBER)
                .membershipStatus(MembershipStatus.ACTIVE)
                .build();

        TaskResponseDTO realTask = TaskResponseDTO.builder()
                .id(UUID.randomUUID()).title("Kitchen cleaning")
                .category(TaskCategory.KITCHEN_CLEANING).categoryLabel("Kitchen cleaning")
                .priority(TaskPriority.MEDIUM).status(TaskStatus.PENDING)
                .dueAt(LocalDate.of(2026, 12, 30).atTime(20, 0).atZone(ZoneId.of("Asia/Kolkata")).toInstant())
                .projected(false).recurring(true)
                .build();
        TaskResponseDTO projTask = TaskResponseDTO.builder()
                .id(null).scheduleId(UUID.randomUUID()).title("Trash rotation")
                .category(TaskCategory.GARBAGE_DISPOSAL).categoryLabel("Garbage disposal")
                .priority(TaskPriority.LOW).status(TaskStatus.PENDING)
                .dueAt(LocalDate.of(2027, 1, 2).atTime(9, 0).atZone(ZoneId.of("Asia/Kolkata")).toInstant())
                .projected(true).recurring(true)
                .build();

        when(memberRepository.findActiveByUserId(userId)).thenReturn(Optional.of(active));
        when(taskService.getCalendarTasks(eq(userId), any(), any(), eq(null), eq(null), eq(true)))
                .thenReturn(List.of(realTask, projTask));

        WeeklyPlannerResponseDTO planner = service.getWeeklyPlanner(userId, LocalDate.of(2026, 12, 30));
        assertThat(planner.isAvailable()).isTrue();
        assertThat(planner.getWeekStart()).isEqualTo(LocalDate.of(2026, 12, 28));
        assertThat(planner.getWeekEnd()).isEqualTo(LocalDate.of(2027, 1, 3));
        assertThat(planner.getDays()).hasSize(7);
        assertThat(planner.getDays().get(2).isToday()).isTrue(); // Wed 30 Dec
        assertThat(planner.getDays().get(2).getTasks().get(0).isCanComplete()).isTrue();
        assertThat(planner.getDays().get(5).getTasks().get(0).isProjected()).isTrue(); // Sat 2 Jan
        assertThat(planner.getDays().get(5).getTasks().get(0).isCanComplete()).isFalse();
        assertThat(AttentionPriority.OVERDUE.getRank()).isLessThan(AttentionPriority.FINANCIAL_CONFIRMATION.getRank());
        assertThat(AttentionType.OVERDUE_TASK).isNotNull();
    }
}
