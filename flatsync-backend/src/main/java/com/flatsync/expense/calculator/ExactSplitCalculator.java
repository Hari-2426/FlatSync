package com.flatsync.expense.calculator;

import com.flatsync.exception.BadRequestException;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Component
public class ExactSplitCalculator {

    public Map<UUID, BigDecimal> calculate(BigDecimal totalAmount, Map<UUID, BigDecimal> exactShares) {
        if (exactShares == null || exactShares.isEmpty()) {
            throw new BadRequestException("EMPTY_PARTICIPANTS", "Select at least one participant.");
        }
        if (totalAmount == null || totalAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("INVALID_AMOUNT", "Expense amount must be greater than zero.");
        }
        if (totalAmount.stripTrailingZeros().scale() > 2) {
            throw new BadRequestException("INVALID_PRECISION", "Amount can have at most two decimal places.");
        }
        long totalPaise = totalAmount.setScale(2, RoundingMode.UNNECESSARY).movePointRight(2).longValueExact();
        long sumPaise = 0L;
        Map<UUID, BigDecimal> result = new LinkedHashMap<>();

        for (Map.Entry<UUID, BigDecimal> e : exactShares.entrySet()) {
            BigDecimal share = e.getValue();
            if (share == null || share.compareTo(BigDecimal.ZERO) < 0) {
                throw new BadRequestException("INVALID_SHARE", "Participant shares cannot be negative.");
            }
            if (share.stripTrailingZeros().scale() > 2) {
                throw new BadRequestException("INVALID_PRECISION", "Each share can have at most two decimal places.");
            }
            long paise = share.setScale(2, RoundingMode.UNNECESSARY).movePointRight(2).longValueExact();
            sumPaise += paise;
            result.put(e.getKey(), BigDecimal.valueOf(paise, 2));
        }
        if (sumPaise != totalPaise) {
            BigDecimal diff = BigDecimal.valueOf(totalPaise - sumPaise, 2);
            throw new BadRequestException("SPLIT_SUM_MISMATCH",
                    "Split amounts must add up exactly to " + totalAmount.setScale(2, RoundingMode.UNNECESSARY)
                            + " (difference: " + diff + ").");
        }
        return result;
    }
}
