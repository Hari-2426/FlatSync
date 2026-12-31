package com.flatsync.expense.calculator;

import com.flatsync.exception.BadRequestException;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Largest-remainder percentage allocator in integer paise.
 * Validates exact 100% total and guarantees allocated paise sum exactly to totalAmount.
 */
@Component
public class PercentageSplitCalculator {

    private static final BigDecimal HUNDRED = new BigDecimal("100");

    public Map<UUID, BigDecimal> calculate(BigDecimal totalAmount, Map<UUID, BigDecimal> percentages) {
        if (percentages == null || percentages.isEmpty()) {
            throw new BadRequestException("EMPTY_PARTICIPANTS", "Select at least one participant.");
        }
        if (totalAmount == null || totalAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("INVALID_AMOUNT", "Expense amount must be greater than zero.");
        }
        if (totalAmount.stripTrailingZeros().scale() > 2) {
            throw new BadRequestException("INVALID_PRECISION", "Amount can have at most two decimal places.");
        }

        BigDecimal totalPct = BigDecimal.ZERO;
        for (BigDecimal p : percentages.values()) {
            if (p == null || p.compareTo(BigDecimal.ZERO) < 0 || p.compareTo(HUNDRED) > 0) {
                throw new BadRequestException("INVALID_PERCENTAGE", "Percentages must be between 0 and 100.");
            }
            totalPct = totalPct.add(p);
        }
        if (totalPct.compareTo(HUNDRED) != 0) {
            throw new BadRequestException("PERCENTAGE_SUM_INVALID",
                    "Percentages must add up to exactly 100% (currently " + totalPct.stripTrailingZeros().toPlainString() + "%).");
        }

        long totalPaise = totalAmount.setScale(2, RoundingMode.UNNECESSARY).movePointRight(2).longValueExact();
        BigDecimal totalPaiseBd = BigDecimal.valueOf(totalPaise);

        List<Row> rows = new ArrayList<>();
        long flooredSum = 0L;
        int order = 0;
        for (Map.Entry<UUID, BigDecimal> e : percentages.entrySet()) {
            BigDecimal exactPaise = totalPaiseBd.multiply(e.getValue()).divide(HUNDRED, 10, RoundingMode.HALF_UP);
            long floor = exactPaise.longValue();
            BigDecimal rem = exactPaise.subtract(BigDecimal.valueOf(floor));
            flooredSum += floor;
            rows.add(new Row(e.getKey(), floor, rem, order++));
        }

        long left = totalPaise - flooredSum;
        List<Row> byRemainder = new ArrayList<>(rows);
        byRemainder.sort(Comparator.comparing((Row r) -> r.remainder).reversed().thenComparingInt(r -> r.order));
        for (int i = 0; i < left; i++) {
            byRemainder.get(i % byRemainder.size()).paise += 1;
        }

        Map<UUID, BigDecimal> result = new LinkedHashMap<>();
        rows.sort(Comparator.comparingInt(r -> r.order));
        for (Row r : rows) {
            result.put(r.memberId, BigDecimal.valueOf(r.paise, 2));
        }
        return result;
    }

    private static class Row {
        final UUID memberId;
        long paise;
        final BigDecimal remainder;
        final int order;

        Row(UUID memberId, long paise, BigDecimal remainder, int order) {
            this.memberId = memberId;
            this.paise = paise;
            this.remainder = remainder;
            this.order = order;
        }
    }
}
