package com.flatsync.expense.calculator;

import com.flatsync.exception.BadRequestException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ExpenseSplitCalculatorsTest {

    private final EqualSplitCalculator equalCalc = new EqualSplitCalculator();
    private final ExactSplitCalculator exactCalc = new ExactSplitCalculator();
    private final PercentageSplitCalculator pctCalc = new PercentageSplitCalculator();

    @Test
    void equalSplitHandles100DividedBy3WithStablePaiseRemainder() {
        UUID a = UUID.randomUUID(), b = UUID.randomUUID(), c = UUID.randomUUID();
        Map<UUID, BigDecimal> res = equalCalc.calculate(new BigDecimal("100"), List.of(a, b, c));
        assertEquals(new BigDecimal("33.34"), res.get(a));
        assertEquals(new BigDecimal("33.33"), res.get(b));
        assertEquals(new BigDecimal("33.33"), res.get(c));
    }

    @Test
    void equalSplitHandles2000DividedBy4AndRejectsInvalidPrecision() {
        UUID a = UUID.randomUUID(), b = UUID.randomUUID(), c = UUID.randomUUID(), d = UUID.randomUUID();
        Map<UUID, BigDecimal> res = equalCalc.calculate(new BigDecimal("2000.00"), List.of(a, b, c, d));
        res.values().forEach(v -> assertEquals(new BigDecimal("500.00"), v));

        assertThrows(BadRequestException.class, () -> equalCalc.calculate(new BigDecimal("10.123"), List.of(a, b)));
        assertThrows(BadRequestException.class, () -> equalCalc.calculate(new BigDecimal("100"), List.of()));
    }

    @Test
    void exactSplitValidatesSumAndNegatives() {
        UUID a = UUID.randomUUID(), b = UUID.randomUUID(), c = UUID.randomUUID(), d = UUID.randomUUID();
        Map<UUID, BigDecimal> shares = new LinkedHashMap<>();
        shares.put(a, new BigDecimal("800"));
        shares.put(b, new BigDecimal("500"));
        shares.put(c, new BigDecimal("400"));
        shares.put(d, new BigDecimal("300"));
        Map<UUID, BigDecimal> res = exactCalc.calculate(new BigDecimal("2000"), shares);
        assertEquals(new BigDecimal("800.00"), res.get(a));

        shares.put(d, new BigDecimal("299.99"));
        assertThrows(BadRequestException.class, () -> exactCalc.calculate(new BigDecimal("2000"), shares));

        shares.put(c, new BigDecimal("-10"));
        shares.put(d, new BigDecimal("710"));
        assertThrows(BadRequestException.class, () -> exactCalc.calculate(new BigDecimal("2000"), shares));
    }

    @Test
    void percentageSplitUsesLargestRemainderAndValidates100Percent() {
        UUID a = UUID.randomUUID(), b = UUID.randomUUID(), c = UUID.randomUUID(), d = UUID.randomUUID();
        Map<UUID, BigDecimal> pct = new LinkedHashMap<>();
        pct.put(a, new BigDecimal("40"));
        pct.put(b, new BigDecimal("30"));
        pct.put(c, new BigDecimal("20"));
        pct.put(d, new BigDecimal("10"));
        Map<UUID, BigDecimal> res = pctCalc.calculate(new BigDecimal("2000"), pct);
        assertEquals(new BigDecimal("800.00"), res.get(a));
        assertEquals(new BigDecimal("600.00"), res.get(b));
        assertEquals(new BigDecimal("400.00"), res.get(c));
        assertEquals(new BigDecimal("200.00"), res.get(d));

        // Largest-remainder exact sum check on 100 INR
        Map<UUID, BigDecimal> thirds = new LinkedHashMap<>();
        thirds.put(a, new BigDecimal("33.33"));
        thirds.put(b, new BigDecimal("33.33"));
        thirds.put(c, new BigDecimal("33.34"));
        Map<UUID, BigDecimal> thirdRes = pctCalc.calculate(new BigDecimal("100"), thirds);
        BigDecimal sum = thirdRes.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        assertEquals(new BigDecimal("100.00"), sum);

        thirds.put(c, new BigDecimal("30"));
        assertThrows(BadRequestException.class, () -> pctCalc.calculate(new BigDecimal("100"), thirds));
    }
}
