package com.flatsync.balance.serviceimpl;

import com.flatsync.balance.calculator.DebtSimplificationCalculator;
import com.flatsync.balance.responsedtos.SuggestedSettlementResponseDTO;
import com.flatsync.balance.service.DebtSimplificationService;
import com.flatsync.settlement.repository.SettlementRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DebtSimplificationServiceImpl implements DebtSimplificationService {

    private final DebtSimplificationCalculator calculator;
    private final SettlementRepository settlementRepository;

    @Override
    @Transactional(readOnly = true)
    public List<SuggestedSettlementResponseDTO> simplify(
            UUID householdId,
            UUID viewerId,
            Map<UUID, BigDecimal> netBalances,
            Map<UUID, String> names,
            Map<UUID, String> avatars
    ) {
        return calculator.simplify(netBalances).stream().map(t -> {
            BigDecimal pending = settlementRepository.sumPendingBetween(householdId, t.fromUserId(), t.toUserId())
                    .setScale(2, RoundingMode.HALF_UP);
            BigDecimal remaining = t.amount().subtract(pending).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
            return SuggestedSettlementResponseDTO.builder()
                    .fromUserId(t.fromUserId())
                    .fromUserName(names.getOrDefault(t.fromUserId(), "Member"))
                    .fromAvatarUrl(avatars.get(t.fromUserId()))
                    .toUserId(t.toUserId())
                    .toUserName(names.getOrDefault(t.toUserId(), "Member"))
                    .toAvatarUrl(avatars.get(t.toUserId()))
                    .amount(t.amount())
                    .pendingReservedAmount(pending)
                    .remainingAmount(remaining)
                    .involvesMe(t.fromUserId().equals(viewerId) || t.toUserId().equals(viewerId))
                    .build();
        }).toList();
    }
}
