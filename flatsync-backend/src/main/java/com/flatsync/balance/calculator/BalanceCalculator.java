package com.flatsync.balance.calculator;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Component
public class BalanceCalculator {

    public BigDecimal sum(Collection<BigDecimal> values) {
        BigDecimal total = BigDecimal.ZERO.setScale(2, RoundingMode.UNNECESSARY);
        if (values == null) return total;
        for (BigDecimal v : values) {
            if (v != null) total = total.add(v.setScale(2, RoundingMode.HALF_UP));
        }
        return total.setScale(2, RoundingMode.HALF_UP);
    }

    public boolean verifyZeroSum(Map<UUID, BigDecimal> balances) {
        return sum(balances.values()).compareTo(BigDecimal.ZERO) == 0;
    }

    public Map<UUID, BigDecimal> scaleTwo(Map<UUID, BigDecimal> raw) {
        Map<UUID, BigDecimal> out = new LinkedHashMap<>();
        raw.forEach((k, v) -> out.put(k, (v != null ? v : BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)));
        return out;
    }
}
