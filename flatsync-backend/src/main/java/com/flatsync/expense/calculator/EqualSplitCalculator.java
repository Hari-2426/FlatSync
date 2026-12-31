package com.flatsync.expense.calculator;

import com.flatsync.exception.BadRequestException;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Allocates total INR expense equally in integer paise.
 * Example: Rs. 100 / 3 -> [33.34, 33.33, 33.33] with stable participant order.
 */
@Component
public class EqualSplitCalculator {

    public Map<UUID, BigDecimal> calculate(BigDecimal totalAmount, List<UUID> participantIds) {
        if (participantIds == null || participantIds.isEmpty()) {
            throw new BadRequestException("EMPTY_PARTICIPANTS", "Select at least one participant.");
        }
        long totalPaise = toPaise(totalAmount);
        int n = participantIds.size();
        long base = totalPaise / n;
        long remainder = totalPaise % n;

        Map<UUID, BigDecimal> result = new LinkedHashMap<>();
        for (int i = 0; i < n; i++) {
            long sharePaise = base + (i < remainder ? 1 : 0);
            result.put(participantIds.get(i), fromPaise(sharePaise));
        }
        return result;
    }

    public long toPaise(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("INVALID_AMOUNT", "Expense amount must be greater than zero.");
        }
        if (amount.stripTrailingZeros().scale() > 2) {
            throw new BadRequestException("INVALID_PRECISION", "Amount can have at most two decimal places.");
        }
        return amount.setScale(2, RoundingMode.UNNECESSARY).movePointRight(2).longValueExact();
    }

    public BigDecimal fromPaise(long paise) {
        return BigDecimal.valueOf(paise, 2);
    }
}
