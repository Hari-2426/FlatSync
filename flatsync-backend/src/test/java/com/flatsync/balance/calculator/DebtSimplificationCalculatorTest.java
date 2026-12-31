package com.flatsync.balance.calculator;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DebtSimplificationCalculatorTest {

    private final BalanceCalculator balanceCalc = new BalanceCalculator();
    private final DebtSimplificationCalculator simplifyCalc = new DebtSimplificationCalculator();

    @Test
    void mandatory27000FourMemberExampleSumsToZeroAndSimplifiesCleanly() {
        UUID nandan = UUID.fromString("00000000-0000-0000-0000-000000000001");
        UUID hari   = UUID.fromString("00000000-0000-0000-0000-000000000002");
        UUID sai    = UUID.fromString("00000000-0000-0000-0000-000000000003");
        UUID rahul  = UUID.fromString("00000000-0000-0000-0000-000000000004");

        // Total paid = 20000 + 4000 + 2000 + 1000 = 27000; equal share = 6750
        Map<UUID, BigDecimal> nets = new LinkedHashMap<>();
        nets.put(nandan, new BigDecimal("13250.00"));
        nets.put(hari,   new BigDecimal("-2750.00"));
        nets.put(sai,    new BigDecimal("-4750.00"));
        nets.put(rahul,  new BigDecimal("-5750.00"));

        assertTrue(balanceCalc.verifyZeroSum(nets));

        List<DebtSimplificationCalculator.Transfer> transfers = simplifyCalc.simplify(nets);
        assertEquals(3, transfers.size());
        BigDecimal totalTransferred = transfers.stream()
                .map(DebtSimplificationCalculator.Transfer::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        assertEquals(new BigDecimal("13250.00"), totalTransferred);
        assertTrue(transfers.stream().allMatch(t -> t.toUserId().equals(nandan)));
    }

    @Test
    void transitiveChainReducesToSingleTransfer() {
        UUID nandan = UUID.randomUUID();
        UUID hari   = UUID.randomUUID();
        UUID sai    = UUID.randomUUID();

        // Nandan owes Hari 500, Hari owes Sai 500 -> Nandan -500, Hari 0, Sai +500
        Map<UUID, BigDecimal> nets = new LinkedHashMap<>();
        nets.put(nandan, new BigDecimal("-500.00"));
        nets.put(hari,   BigDecimal.ZERO);
        nets.put(sai,    new BigDecimal("500.00"));

        List<DebtSimplificationCalculator.Transfer> transfers = simplifyCalc.simplify(nets);
        assertEquals(1, transfers.size());
        assertEquals(nandan, transfers.get(0).fromUserId());
        assertEquals(sai, transfers.get(0).toUserId());
        assertEquals(new BigDecimal("500.00"), transfers.get(0).amount());
    }
}
