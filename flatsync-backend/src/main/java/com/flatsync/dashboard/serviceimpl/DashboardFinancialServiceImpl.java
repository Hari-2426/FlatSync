package com.flatsync.dashboard.serviceimpl;

import com.flatsync.balance.responsedtos.BalanceResponseDTO;
import com.flatsync.balance.service.BalanceService;
import com.flatsync.dashboard.constants.DashboardConstants;
import com.flatsync.dashboard.responsedtos.FinancialOverviewResponseDTO;
import com.flatsync.dashboard.responsedtos.MonthlySpendingResponseDTO;
import com.flatsync.dashboard.service.DashboardFinancialService;
import com.flatsync.expense.entity.Expense;
import com.flatsync.expense.entity.ExpenseSplit;
import com.flatsync.expense.enums.ExpenseStatus;
import com.flatsync.expense.repository.ExpenseRepository;
import com.flatsync.expense.repository.ExpenseSplitRepository;
import com.flatsync.household.entity.HouseholdMember;
import com.flatsync.household.repository.HouseholdMemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DashboardFinancialServiceImpl implements DashboardFinancialService {

    private static final DateTimeFormatter SHORT_MONTH = DateTimeFormatter.ofPattern("MMM yy", Locale.ENGLISH);
    private static final DateTimeFormatter FULL_MONTH = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter DAY_MONTH = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH);

    private final HouseholdMemberRepository memberRepository;
    private final BalanceService balanceService;
    private final ExpenseRepository expenseRepository;
    private final ExpenseSplitRepository splitRepository;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public FinancialOverviewResponseDTO getFinancialOverview(UUID userId, int months, String scope) {
        String normScope = DashboardConstants.SCOPE_HOUSEHOLD.equalsIgnoreCase(scope)
                ? DashboardConstants.SCOPE_HOUSEHOLD
                : DashboardConstants.SCOPE_PERSONAL;
        int safeMonths = (months == 3 || months == 12) ? months : DashboardConstants.DEFAULT_FINANCIAL_MONTHS;

        HouseholdMember active = memberRepository.findActiveByUserId(userId).orElse(null);
        if (active == null) {
            return buildFormerOrUnavailableResponse(userId, safeMonths, normScope);
        }

        UUID hid = active.getHousehold().getId();
        ZoneId hhZone = ZoneId.of(DashboardConstants.DEFAULT_TIMEZONE);
        LocalDate today = clock.instant().atZone(hhZone).toLocalDate();
        LocalDate joinedDate = active.getJoinedAt() != null
                ? active.getJoinedAt().atZone(hhZone).toLocalDate()
                : today;
        YearMonth joinedYm = YearMonth.from(joinedDate);
        YearMonth curYm = YearMonth.from(today);
        YearMonth prevYm = curYm.minusMonths(1);
        // Fetch one extra prior month so the earliest displayed month has an accurate previousAmount comparison
        YearMonth queryStartYm = curYm.minusMonths(safeMonths);
        YearMonth displayStartYm = curYm.minusMonths(safeMonths - 1L);

        // Reuse authoritative BalanceService & immutable ledger calculations (zero duplication)
        BalanceResponseDTO balanceDTO = balanceService.getHouseholdBalances(hid, userId);
        BigDecimal netBalance = safeScale(balanceDTO.getMyNetBalance());
        String balanceState = netBalance.compareTo(BigDecimal.ZERO) > 0
                ? "OWED"
                : (netBalance.compareTo(BigDecimal.ZERO) < 0 ? "OWES" : "SETTLED");

        // Fetch ONLY POSTED expenses within the bounded window (excludes settlements, reversed, rejected, unconfirmed)
        List<Expense> posted = expenseRepository.findByHouseholdAndStatusAndDateBetween(
                hid, ExpenseStatus.POSTED, queryStartYm.atDay(1), curYm.atEndOfMonth());
        Map<UUID, List<ExpenseSplit>> splitMap = new HashMap<>();
        if (!posted.isEmpty()) {
            splitRepository.findByExpenseIdInWithMember(posted.stream().map(Expense::getId).toList())
                    .forEach(s -> splitMap.computeIfAbsent(s.getExpense().getId(), k -> new ArrayList<>()).add(s));
        }

        Map<YearMonth, BigDecimal> scopeTotals = new LinkedHashMap<>();
        for (YearMonth ym = queryStartYm; !ym.isAfter(curYm); ym = ym.plusMonths(1)) {
            scopeTotals.put(ym, BigDecimal.ZERO);
        }

        BigDecimal mySpendingThisMonth = BigDecimal.ZERO;
        BigDecimal curMtdTotal = BigDecimal.ZERO;
        BigDecimal prevMtdTotal = BigDecimal.ZERO;
        int dayOfMonth = today.getDayOfMonth();
        boolean isPartialMonth = dayOfMonth < today.lengthOfMonth();
        int prevMtdCutoff = Math.min(dayOfMonth, prevYm.lengthOfMonth());

        for (Expense e : posted) {
            List<ExpenseSplit> splits = splitMap.getOrDefault(e.getId(), List.of());
            BigDecimal myShare = splits.stream()
                    .filter(s -> s.getMember().getId().equals(userId))
                    .map(ExpenseSplit::getShareAmount)
                    .findFirst()
                    .orElse(BigDecimal.ZERO);
            BigDecimal value = DashboardConstants.SCOPE_PERSONAL.equals(normScope) ? myShare : e.getTotalAmount();
            LocalDate expDate = e.getExpenseDate();
            YearMonth ym = YearMonth.from(expDate);

            if (scopeTotals.containsKey(ym)) {
                scopeTotals.put(ym, scopeTotals.get(ym).add(value));
            }
            if (ym.equals(curYm)) {
                mySpendingThisMonth = mySpendingThisMonth.add(myShare);
                if (!isPartialMonth || expDate.getDayOfMonth() <= dayOfMonth) {
                    curMtdTotal = curMtdTotal.add(value);
                }
            }
            if (ym.equals(prevYm)) {
                if (!isPartialMonth || expDate.getDayOfMonth() <= prevMtdCutoff) {
                    prevMtdTotal = prevMtdTotal.add(value);
                }
            }
        }

        List<MonthlySpendingResponseDTO> monthly = new ArrayList<>();
        boolean hasAnySpending = false;
        for (int i = 0; i < safeMonths; i++) {
            YearMonth ym = displayStartYm.plusMonths(i);
            BigDecimal amount = safeScale(scopeTotals.getOrDefault(ym, BigDecimal.ZERO));
            BigDecimal prev = ym.equals(curYm) && isPartialMonth
                    ? safeScale(prevMtdTotal)
                    : safeScale(scopeTotals.getOrDefault(ym.minusMonths(1), BigDecimal.ZERO));
            if (amount.compareTo(BigDecimal.ZERO) > 0) hasAnySpending = true;

            BigDecimal changePct = computePercentChange(amount, prev);
            monthly.add(MonthlySpendingResponseDTO.builder()
                    .month(ym.toString())
                    .label(ym.format(SHORT_MONTH))
                    .fullLabel(ym.format(FULL_MONTH))
                    .amount(amount)
                    .previousAmount(prev)
                    .changePercent(changePct)
                    .beforeJoined(ym.isBefore(joinedYm))
                    .partialMonth(ym.equals(curYm) && isPartialMonth)
                    .build());
        }

        BigDecimal scopeCur = safeScale(scopeTotals.getOrDefault(curYm, BigDecimal.ZERO));
        BigDecimal comparisonPrev = safeScale(isPartialMonth ? prevMtdTotal : scopeTotals.getOrDefault(prevYm, BigDecimal.ZERO));
        BigDecimal comparisonCur = safeScale(isPartialMonth ? curMtdTotal : scopeCur);
        boolean comparisonAvailable = comparisonPrev.compareTo(BigDecimal.ZERO) > 0;
        BigDecimal changePercent = computePercentChange(comparisonCur, comparisonPrev);

        String comparisonLabel;
        if (isPartialMonth) {
            LocalDate prevEnd = prevYm.atDay(prevMtdCutoff);
            comparisonLabel = "1–" + today.format(DAY_MONTH) + " vs 1–" + prevEnd.format(DAY_MONTH) + " (MTD)";
        } else {
            comparisonLabel = "Compared with last month";
        }
        String comparisonMessage = comparisonAvailable
                ? null
                : "No previous spending to compare.";

        return FinancialOverviewResponseDTO.builder()
                .available(true)
                .restrictedFormerMember(false)
                .householdId(hid)
                .householdName(active.getHousehold().getName())
                .currency("INR")
                .scope(normScope)
                .months(safeMonths)
                .netBalance(netBalance)
                .balanceState(balanceState)
                .pendingSent(safeScale(balanceDTO.getMyPendingSent()))
                .pendingReceived(safeScale(balanceDTO.getMyPendingReceived()))
                .mySpendingThisMonth(safeScale(mySpendingThisMonth))
                .scopeSpendingThisMonth(scopeCur)
                .previousPeriodSpending(comparisonPrev)
                .changePercent(changePercent)
                .comparisonAvailable(comparisonAvailable)
                .mtdComparison(isPartialMonth)
                .comparisonLabel(comparisonLabel)
                .comparisonMessage(comparisonMessage)
                .hasAnySpending(hasAnySpending)
                .joinedMonth(joinedYm.toString())
                .monthly(monthly)
                .build();
    }

    private FinancialOverviewResponseDTO buildFormerOrUnavailableResponse(UUID userId, int safeMonths, String normScope) {
        List<HouseholdMember> former = memberRepository.findFormerMembershipsByUserId(userId);
        for (HouseholdMember hm : former) {
            UUID hid = hm.getHousehold().getId();
            BigDecimal net = safeScale(balanceService.getMemberNetBalance(hid, userId));
            if (net.compareTo(BigDecimal.ZERO) != 0) {
                // Restricted access: expose ONLY the user's personal balance — never household-wide spending or member data
                return FinancialOverviewResponseDTO.builder()
                        .available(true)
                        .restrictedFormerMember(true)
                        .householdId(hid)
                        .householdName(hm.getHousehold().getName())
                        .currency("INR")
                        .scope(normScope)
                        .months(safeMonths)
                        .netBalance(net)
                        .balanceState(net.compareTo(BigDecimal.ZERO) > 0 ? "OWED" : "OWES")
                        .pendingSent(BigDecimal.ZERO.setScale(2, RoundingMode.UNNECESSARY))
                        .pendingReceived(BigDecimal.ZERO.setScale(2, RoundingMode.UNNECESSARY))
                        .mySpendingThisMonth(BigDecimal.ZERO.setScale(2, RoundingMode.UNNECESSARY))
                        .scopeSpendingThisMonth(BigDecimal.ZERO.setScale(2, RoundingMode.UNNECESSARY))
                        .previousPeriodSpending(BigDecimal.ZERO.setScale(2, RoundingMode.UNNECESSARY))
                        .comparisonAvailable(false)
                        .comparisonMessage("No previous spending to compare.")
                        .hasAnySpending(false)
                        .monthly(List.of())
                        .build();
            }
        }
        return FinancialOverviewResponseDTO.builder()
                .available(false)
                .restrictedFormerMember(false)
                .currency("INR")
                .scope(normScope)
                .months(safeMonths)
                .netBalance(BigDecimal.ZERO.setScale(2, RoundingMode.UNNECESSARY))
                .balanceState("SETTLED")
                .monthly(List.of())
                .build();
    }

    private BigDecimal computePercentChange(BigDecimal current, BigDecimal previous) {
        if (previous == null || previous.compareTo(BigDecimal.ZERO) == 0) {
            return null;
        }
        return current.subtract(previous)
                .multiply(BigDecimal.valueOf(100))
                .divide(previous, 2, RoundingMode.HALF_UP);
    }

    private BigDecimal safeScale(BigDecimal val) {
        return (val != null ? val : BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
    }
}
