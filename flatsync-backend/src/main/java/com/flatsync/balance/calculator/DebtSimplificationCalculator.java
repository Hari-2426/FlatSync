package com.flatsync.balance.calculator;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.UUID;

/**
 * Greedy two-priority-queue debt simplification with deterministic UUID tie-breaking.
 * Operates strictly in integer paise. Does not claim global optimality.
 */
@Component
public class DebtSimplificationCalculator {

    public record Transfer(UUID fromUserId, UUID toUserId, BigDecimal amount) {}

    public List<Transfer> simplify(Map<UUID, BigDecimal> netBalances) {
        if (netBalances == null || netBalances.isEmpty()) {
            return List.of();
        }
        Comparator<Node> order = Comparator.comparingLong((Node n) -> n.paise).reversed()
                .thenComparing(n -> n.userId.toString());

        PriorityQueue<Node> creditors = new PriorityQueue<>(order);
        PriorityQueue<Node> debtors = new PriorityQueue<>(order);

        for (Map.Entry<UUID, BigDecimal> e : netBalances.entrySet()) {
            if (e.getValue() == null) continue;
            long paise = e.getValue().setScale(2, RoundingMode.HALF_UP).movePointRight(2).longValueExact();
            if (paise > 0) creditors.add(new Node(e.getKey(), paise));
            else if (paise < 0) debtors.add(new Node(e.getKey(), -paise));
        }

        List<Transfer> transfers = new ArrayList<>();
        while (!creditors.isEmpty() && !debtors.isEmpty()) {
            Node c = creditors.poll();
            Node d = debtors.poll();
            long amt = Math.min(c.paise, d.paise);
            if (amt > 0) {
                transfers.add(new Transfer(d.userId, c.userId, BigDecimal.valueOf(amt, 2)));
            }
            c.paise -= amt;
            d.paise -= amt;
            if (c.paise > 0) creditors.add(c);
            if (d.paise > 0) debtors.add(d);
        }
        return transfers;
    }

    private static class Node {
        final UUID userId;
        long paise;

        Node(UUID userId, long paise) {
            this.userId = userId;
            this.paise = paise;
        }
    }
}
