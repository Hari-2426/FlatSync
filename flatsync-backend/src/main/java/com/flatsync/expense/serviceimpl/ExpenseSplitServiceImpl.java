package com.flatsync.expense.serviceimpl;

import com.flatsync.exception.BadRequestException;
import com.flatsync.expense.calculator.EqualSplitCalculator;
import com.flatsync.expense.calculator.ExactSplitCalculator;
import com.flatsync.expense.calculator.PercentageSplitCalculator;
import com.flatsync.expense.enums.SplitType;
import com.flatsync.expense.requestdtos.ExpenseSplitRequestDTO;
import com.flatsync.expense.responsedtos.ExpensePreviewResponseDTO;
import com.flatsync.expense.service.ExpenseSplitService;
import com.flatsync.household.entity.HouseholdMember;
import com.flatsync.household.repository.HouseholdMemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ExpenseSplitServiceImpl implements ExpenseSplitService {

    private final EqualSplitCalculator equalCalc;
    private final ExactSplitCalculator exactCalc;
    private final PercentageSplitCalculator pctCalc;
    private final HouseholdMemberRepository memberRepository;

    @Override
    public Map<UUID, BigDecimal> calculateAllocations(
            BigDecimal totalAmount,
            SplitType splitType,
            List<ExpenseSplitRequestDTO> participants
    ) {
        if (participants == null || participants.isEmpty()) {
            throw new BadRequestException("EMPTY_PARTICIPANTS", "Select at least one participant.");
        }
        Set<UUID> seen = new HashSet<>();
        for (ExpenseSplitRequestDTO p : participants) {
            if (!seen.add(p.getMemberId())) {
                throw new BadRequestException("DUPLICATE_PARTICIPANT", "Duplicate participant detected in split.");
            }
        }
        return switch (splitType) {
            case EQUAL -> equalCalc.calculate(totalAmount, participants.stream().map(ExpenseSplitRequestDTO::getMemberId).toList());
            case EXACT -> {
                Map<UUID, BigDecimal> exact = new LinkedHashMap<>();
                for (ExpenseSplitRequestDTO p : participants) exact.put(p.getMemberId(), p.getAmount());
                yield exactCalc.calculate(totalAmount, exact);
            }
            case PERCENTAGE -> {
                Map<UUID, BigDecimal> pct = new LinkedHashMap<>();
                for (ExpenseSplitRequestDTO p : participants) pct.put(p.getMemberId(), p.getPercentage());
                yield pctCalc.calculate(totalAmount, pct);
            }
        };
    }

    @Override
    @Transactional(readOnly = true)
    public ExpensePreviewResponseDTO preview(
            UUID userId,
            BigDecimal totalAmount,
            SplitType splitType,
            List<ExpenseSplitRequestDTO> participants
    ) {
        HouseholdMember me = memberRepository.findActiveByUserId(userId)
                .orElseThrow(() -> new BadRequestException("NO_ACTIVE_HOUSEHOLD", "Create or join a household first."));
        Map<UUID, String> names = new HashMap<>();
        memberRepository.findActiveByHouseholdIdWithUser(me.getHousehold().getId())
                .forEach(m -> names.put(m.getUser().getId(), m.getUser().getFullName()));

        try {
            Map<UUID, BigDecimal> alloc = calculateAllocations(totalAmount, splitType, participants);
            Map<UUID, BigDecimal> pctMap = new HashMap<>();
            participants.forEach(p -> pctMap.put(p.getMemberId(), p.getPercentage()));

            List<ExpensePreviewResponseDTO.PreviewShareDTO> shares = new ArrayList<>();
            BigDecimal sum = BigDecimal.ZERO;
            for (Map.Entry<UUID, BigDecimal> e : alloc.entrySet()) {
                sum = sum.add(e.getValue());
                shares.add(ExpensePreviewResponseDTO.PreviewShareDTO.builder()
                        .memberId(e.getKey())
                        .memberName(names.getOrDefault(e.getKey(), "Member"))
                        .shareAmount(e.getValue())
                        .sharePercentage(pctMap.get(e.getKey()))
                        .build());
            }

            String summary;
            if (splitType == SplitType.EQUAL && !shares.isEmpty()) {
                BigDecimal first = shares.get(0).getShareAmount();
                boolean allSame = shares.stream().allMatch(s -> s.getShareAmount().compareTo(first) == 0);
                summary = allSame
                        ? "Each person pays " + formatInr(first)
                        : "Split equally across " + shares.size() + " members (~" + formatInr(first) + " each)";
            } else {
                summary = "Allocated across " + shares.size() + " member" + (shares.size() == 1 ? "" : "s");
            }

            return ExpensePreviewResponseDTO.builder()
                    .totalAmount(totalAmount.setScale(2, RoundingMode.HALF_UP))
                    .allocatedAmount(sum.setScale(2, RoundingMode.HALF_UP))
                    .remainingAmount(BigDecimal.ZERO.setScale(2, RoundingMode.UNNECESSARY))
                    .valid(true)
                    .summaryText(summary)
                    .shares(shares)
                    .build();
        } catch (BadRequestException ex) {
            BigDecimal allocated = BigDecimal.ZERO;
            if (splitType == SplitType.EXACT && participants != null) {
                for (ExpenseSplitRequestDTO p : participants) {
                    if (p.getAmount() != null) allocated = allocated.add(p.getAmount());
                }
            }
            BigDecimal safeTotal = totalAmount != null ? totalAmount : BigDecimal.ZERO;
            return ExpensePreviewResponseDTO.builder()
                    .totalAmount(safeTotal)
                    .allocatedAmount(allocated)
                    .remainingAmount(safeTotal.subtract(allocated))
                    .valid(false)
                    .errorMessage(ex.getMessage())
                    .shares(List.of())
                    .build();
        }
    }

    private String formatInr(BigDecimal val) {
        NumberFormat nf = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));
        nf.setMaximumFractionDigits(val.stripTrailingZeros().scale() > 0 ? 2 : 0);
        nf.setMinimumFractionDigits(0);
        return nf.format(val);
    }
}
