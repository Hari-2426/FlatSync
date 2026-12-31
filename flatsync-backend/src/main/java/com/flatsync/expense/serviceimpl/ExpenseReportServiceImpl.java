package com.flatsync.expense.serviceimpl;

import com.flatsync.expense.constants.ExpenseConstants;
import com.flatsync.expense.entity.Expense;
import com.flatsync.expense.entity.ExpenseSplit;
import com.flatsync.expense.enums.ExpenseCategory;
import com.flatsync.expense.enums.ExpenseStatus;
import com.flatsync.expense.repository.ExpenseRepository;
import com.flatsync.expense.repository.ExpenseSplitRepository;
import com.flatsync.expense.responsedtos.ExpenseReportResponseDTO;
import com.flatsync.expense.service.ExpenseReportService;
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
public class ExpenseReportServiceImpl implements ExpenseReportService {

    private final HouseholdMemberRepository memberRepository;
    private final ExpenseRepository expenseRepository;
    private final ExpenseSplitRepository splitRepository;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public ExpenseReportResponseDTO getSummary(UUID userId, String scope, int months) {
        String normScope = "HOUSEHOLD".equalsIgnoreCase(scope) ? "HOUSEHOLD" : "PERSONAL";
        int safeMonths = (months == 3 || months == 12) ? months : 6;
        HouseholdMember me = memberRepository.findActiveByUserId(userId).orElse(null);
        if (me == null) {
            return ExpenseReportResponseDTO.builder()
                    .scope(normScope)
                    .months(safeMonths)
                    .currentMonthTotal(BigDecimal.ZERO)
                    .previousMonthTotal(BigDecimal.ZERO)
                    .myTotalShare(BigDecimal.ZERO)
                    .myTotalPaid(BigDecimal.ZERO)
                    .categories(List.of())
                    .monthly(List.of())
                    .build();
        }
        UUID hid = me.getHousehold().getId();
        LocalDate today = clock.instant().atZone(ZoneId.of(ExpenseConstants.DEFAULT_TIMEZONE)).toLocalDate();
        YearMonth curYm = YearMonth.from(today);
        YearMonth prevYm = curYm.minusMonths(1);
        YearMonth startYm = curYm.minusMonths(safeMonths - 1L);

        List<Expense> posted = expenseRepository.findByHouseholdAndStatusAndDateBetween(
                hid, ExpenseStatus.POSTED, startYm.atDay(1), curYm.atEndOfMonth());
        Map<UUID, List<ExpenseSplit>> splitMap = new HashMap<>();
        if (!posted.isEmpty()) {
            splitRepository.findByExpenseIdInWithMember(posted.stream().map(Expense::getId).toList())
                    .forEach(s -> splitMap.computeIfAbsent(s.getExpense().getId(), k -> new ArrayList<>()).add(s));
        }

        Map<YearMonth, BigDecimal> monthTotals = new LinkedHashMap<>();
        for (int i = 0; i < safeMonths; i++) {
            monthTotals.put(startYm.plusMonths(i), BigDecimal.ZERO);
        }
        Map<ExpenseCategory, BigDecimal> catTotals = new EnumMap<>(ExpenseCategory.class);
        BigDecimal curTotal = BigDecimal.ZERO;
        BigDecimal prevTotal = BigDecimal.ZERO;
        BigDecimal myShare = BigDecimal.ZERO;
        BigDecimal myPaid = BigDecimal.ZERO;
        BigDecimal grandTotal = BigDecimal.ZERO;

        for (Expense e : posted) {
            List<ExpenseSplit> splits = splitMap.getOrDefault(e.getId(), List.of());
            BigDecimal userShare = splits.stream()
                    .filter(s -> s.getMember().getId().equals(userId))
                    .map(ExpenseSplit::getShareAmount)
                    .findFirst().orElse(BigDecimal.ZERO);
            BigDecimal val = "PERSONAL".equals(normScope) ? userShare : e.getTotalAmount();
            YearMonth ym = YearMonth.from(e.getExpenseDate());

            if (monthTotals.containsKey(ym)) {
                monthTotals.put(ym, monthTotals.get(ym).add(val));
            }
            if (ym.equals(curYm)) {
                curTotal = curTotal.add(val);
                myShare = myShare.add(userShare);
                if (e.getPaidBy().getId().equals(userId)) {
                    myPaid = myPaid.add(e.getTotalAmount());
                }
            }
            if (ym.equals(prevYm)) {
                prevTotal = prevTotal.add(val);
            }
            if (val.compareTo(BigDecimal.ZERO) > 0) {
                catTotals.merge(e.getCategory(), val, BigDecimal::add);
                grandTotal = grandTotal.add(val);
            }
        }

        final BigDecimal denom = grandTotal;
        List<ExpenseReportResponseDTO.CategorySliceDTO> categories = catTotals.entrySet().stream()
                .map(en -> ExpenseReportResponseDTO.CategorySliceDTO.builder()
                        .category(en.getKey().name())
                        .label(en.getKey().getLabel())
                        .amount(en.getValue().setScale(2, RoundingMode.HALF_UP))
                        .percentage(denom.compareTo(BigDecimal.ZERO) > 0
                                ? en.getValue().multiply(BigDecimal.valueOf(100)).divide(denom, 1, RoundingMode.HALF_UP)
                                : BigDecimal.ZERO)
                        .build())
                .sorted(Comparator.comparing(ExpenseReportResponseDTO.CategorySliceDTO::getAmount).reversed())
                .toList();

        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MMM yy", Locale.ENGLISH);
        List<ExpenseReportResponseDTO.MonthlyPointDTO> monthly = monthTotals.entrySet().stream()
                .map(en -> ExpenseReportResponseDTO.MonthlyPointDTO.builder()
                        .month(en.getKey().toString())
                        .label(en.getKey().format(fmt))
                        .amount(en.getValue().setScale(2, RoundingMode.HALF_UP))
                        .build())
                .toList();

        ExpenseReportResponseDTO.CategorySliceDTO top = categories.isEmpty() ? null : categories.get(0);
        return ExpenseReportResponseDTO.builder()
                .scope(normScope)
                .months(safeMonths)
                .currentMonthTotal(curTotal.setScale(2, RoundingMode.HALF_UP))
                .previousMonthTotal(prevTotal.setScale(2, RoundingMode.HALF_UP))
                .myTotalShare(myShare.setScale(2, RoundingMode.HALF_UP))
                .myTotalPaid(myPaid.setScale(2, RoundingMode.HALF_UP))
                .highestCategoryLabel(top != null ? top.getLabel() : null)
                .highestCategoryAmount(top != null ? top.getAmount() : BigDecimal.ZERO)
                .categories(categories)
                .monthly(monthly)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ExpenseReportResponseDTO.CategorySliceDTO> getCategories(UUID userId, String scope, int months) {
        return getSummary(userId, scope, months).getCategories();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ExpenseReportResponseDTO.MonthlyPointDTO> getMonthly(UUID userId, String scope, int months) {
        return getSummary(userId, scope, months).getMonthly();
    }
}
