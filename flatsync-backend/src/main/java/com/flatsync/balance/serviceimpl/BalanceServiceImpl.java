package com.flatsync.balance.serviceimpl;

import com.flatsync.balance.calculator.BalanceCalculator;
import com.flatsync.balance.entity.LedgerEntry;
import com.flatsync.balance.enums.LedgerEntryType;
import com.flatsync.balance.repository.LedgerEntryRepository;
import com.flatsync.balance.responsedtos.BalanceBreakdownResponseDTO;
import com.flatsync.balance.responsedtos.BalanceResponseDTO;
import com.flatsync.balance.responsedtos.MemberBalanceResponseDTO;
import com.flatsync.balance.responsedtos.SuggestedSettlementResponseDTO;
import com.flatsync.balance.service.BalanceService;
import com.flatsync.balance.service.DebtSimplificationService;
import com.flatsync.exception.BadRequestException;
import com.flatsync.expense.repository.ExpenseRepository;
import com.flatsync.household.entity.HouseholdMember;
import com.flatsync.household.enums.MembershipStatus;
import com.flatsync.household.repository.HouseholdMemberRepository;
import com.flatsync.profile.entity.UserProfile;
import com.flatsync.profile.repository.UserProfileRepository;
import com.flatsync.settlement.repository.SettlementCorrectionRepository;
import com.flatsync.settlement.repository.SettlementRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BalanceServiceImpl implements BalanceService {

    private final LedgerEntryRepository entryRepository;
    private final HouseholdMemberRepository memberRepository;
    private final UserProfileRepository userProfileRepository;
    private final ExpenseRepository expenseRepository;
    private final SettlementRepository settlementRepository;
    private final SettlementCorrectionRepository correctionRepository;
    private final BalanceCalculator balanceCalculator;
    private final DebtSimplificationService debtSimplificationService;

    @Override
    @Transactional(readOnly = true)
    public BalanceResponseDTO getMyBalances(UUID userId) {
        HouseholdMember me = memberRepository.findActiveByUserId(userId).orElse(null);
        if (me == null) {
            return BalanceResponseDTO.builder()
                    .myNetBalance(BigDecimal.ZERO.setScale(2, RoundingMode.UNNECESSARY))
                    .myPendingSent(BigDecimal.ZERO.setScale(2, RoundingMode.UNNECESSARY))
                    .myPendingReceived(BigDecimal.ZERO.setScale(2, RoundingMode.UNNECESSARY))
                    .zeroSumValid(true)
                    .allSettled(true)
                    .members(List.of())
                    .suggestions(List.of())
                    .build();
        }
        return getHouseholdBalances(me.getHousehold().getId(), userId);
    }

    @Override
    @Transactional(readOnly = true)
    public BalanceResponseDTO getHouseholdBalances(UUID householdId, UUID viewerId) {
        List<HouseholdMember> activeMembers = memberRepository.findActiveByHouseholdIdWithUser(householdId);
        List<LedgerEntry> entries = entryRepository.findAllByHouseholdIdWithMember(householdId);

        Map<UUID, MemberAcc> accMap = new LinkedHashMap<>();
        Map<UUID, String> names = new HashMap<>();
        for (HouseholdMember m : activeMembers) {
            UUID uid = m.getUser().getId();
            accMap.put(uid, new MemberAcc(uid, m.getUser().getFullName(), true));
            names.put(uid, m.getUser().getFullName());
        }

        for (LedgerEntry e : entries) {
            UUID uid = e.getMember().getId();
            boolean isActive = e.getMembership().getMembershipStatus() == MembershipStatus.ACTIVE;
            MemberAcc acc = accMap.computeIfAbsent(uid, k -> new MemberAcc(uid, e.getMember().getFullName(), isActive));
            names.putIfAbsent(uid, e.getMember().getFullName());
            acc.net = acc.net.add(e.getSignedAmount());

            if (e.getEntryType() == LedgerEntryType.EXPENSE_PAID) {
                acc.paid = acc.paid.add(e.getSignedAmount());
            } else if (e.getEntryType() == LedgerEntryType.EXPENSE_SHARE) {
                acc.share = acc.share.add(e.getSignedAmount().abs());
            } else if (e.getEntryType() == LedgerEntryType.SETTLEMENT_SENT) {
                acc.sent = acc.sent.add(e.getSignedAmount().abs());
            } else if (e.getEntryType() == LedgerEntryType.SETTLEMENT_RECEIVED) {
                acc.received = acc.received.add(e.getSignedAmount().abs());
            }
        }

        Map<UUID, String> avatars = loadAvatars(new ArrayList<>(accMap.keySet()));
        Map<UUID, BigDecimal> netBalances = new LinkedHashMap<>();
        List<MemberBalanceResponseDTO> memberDTOs = new ArrayList<>();
        for (MemberAcc a : accMap.values()) {
            BigDecimal net = a.net.setScale(2, RoundingMode.HALF_UP);
            netBalances.put(a.userId, net);
            memberDTOs.add(MemberBalanceResponseDTO.builder()
                    .userId(a.userId)
                    .displayName(a.name)
                    .avatarUrl(avatars.get(a.userId))
                    .activeMember(a.active)
                    .netBalance(net)
                    .totalPaid(a.paid.setScale(2, RoundingMode.HALF_UP))
                    .totalShare(a.share.setScale(2, RoundingMode.HALF_UP))
                    .settlementsSent(a.sent.setScale(2, RoundingMode.HALF_UP))
                    .settlementsReceived(a.received.setScale(2, RoundingMode.HALF_UP))
                    .build());
        }
        memberDTOs.sort(Comparator.comparing(MemberBalanceResponseDTO::getDisplayName));

        List<SuggestedSettlementResponseDTO> suggestions =
                debtSimplificationService.simplify(householdId, viewerId, netBalances, names, avatars);

        BigDecimal myNet = netBalances.getOrDefault(viewerId, BigDecimal.ZERO.setScale(2, RoundingMode.UNNECESSARY));
        BigDecimal myPendingSent = settlementRepository.sumPendingSentBy(householdId, viewerId).setScale(2, RoundingMode.HALF_UP);
        BigDecimal myPendingRecv = settlementRepository.findPendingByHouseholdId(householdId).stream()
                .filter(s -> s.getReceiver().getId().equals(viewerId))
                .map(s -> s.getAmount())
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        boolean allSettled = netBalances.values().stream().allMatch(v -> v.compareTo(BigDecimal.ZERO) == 0);
        return BalanceResponseDTO.builder()
                .myNetBalance(myNet)
                .myPendingSent(myPendingSent)
                .myPendingReceived(myPendingRecv)
                .zeroSumValid(balanceCalculator.verifyZeroSum(netBalances))
                .allSettled(allSettled)
                .members(memberDTOs)
                .suggestions(suggestions)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal getMemberNetBalance(UUID householdId, UUID userId) {
        BigDecimal raw = entryRepository.sumNetBalanceForMember(householdId, userId);
        return (raw != null ? raw : BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    @Transactional(readOnly = true)
    public Map<UUID, BigDecimal> getAllNetBalances(UUID householdId) {
        Map<UUID, BigDecimal> map = new LinkedHashMap<>();
        for (LedgerEntry e : entryRepository.findAllByHouseholdIdWithMember(householdId)) {
            map.merge(e.getMember().getId(), e.getSignedAmount(), BigDecimal::add);
        }
        return balanceCalculator.scaleTwo(map);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BalanceBreakdownResponseDTO> getMyBreakdown(UUID userId) {
        HouseholdMember me = memberRepository.findActiveByUserId(userId).orElse(null);
        if (me == null) return List.of();
        return entryRepository.findByHouseholdAndMemberWithTx(me.getHousehold().getId(), userId).stream()
                .map(e -> BalanceBreakdownResponseDTO.builder()
                        .ledgerEntryId(e.getId())
                        .sourceId(e.getTransaction().getSourceId())
                        .sourceType(e.getTransaction().getSourceType().name())
                        .entryType(e.getEntryType().name())
                        .signedAmount(e.getSignedAmount())
                        .createdAt(e.getCreatedAt())
                        .build())
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<SuggestedSettlementResponseDTO> getSuggestions(UUID userId) {
        return getMyBalances(userId).getSuggestions();
    }

    @Override
    @Transactional(readOnly = true)
    public void assertMemberCanLeaveHousehold(UUID householdId, UUID userId) {
        BigDecimal net = getMemberNetBalance(householdId, userId);
        if (net.compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException("OUTSTANDING_BALANCE",
                    "Please settle your outstanding balance of " + formatInr(net.abs()) + " before leaving this flat.");
        }
        if (net.compareTo(BigDecimal.ZERO) > 0) {
            throw new BadRequestException("OUTSTANDING_BALANCE",
                    "You still have " + formatInr(net) + " to receive. Resolve your outstanding balance before leaving.");
        }
        if (settlementRepository.countPendingForUser(householdId, userId) > 0) {
            throw new BadRequestException("PENDING_SETTLEMENT",
                    "Resolve pending settlement confirmations before leaving this flat.");
        }
        if (expenseRepository.countPendingPayerApprovalsForUser(householdId, userId) > 0) {
            throw new BadRequestException("PENDING_PAYER_APPROVAL",
                    "Resolve pending payer confirmations before leaving this flat.");
        }
        if (correctionRepository.countPendingForUser(householdId, userId) > 0) {
            throw new BadRequestException("PENDING_CORRECTION",
                    "Resolve pending settlement corrections before leaving this flat.");
        }
    }

    @Override
    @Transactional(readOnly = true)
    public void assertHouseholdCanArchive(UUID householdId) {
        Map<UUID, BigDecimal> balances = getAllNetBalances(householdId);
        boolean anyUnsettled = balances.values().stream().anyMatch(v -> v.compareTo(BigDecimal.ZERO) != 0);
        if (anyUnsettled) {
            throw new BadRequestException("OUTSTANDING_BALANCES",
                    "Settle all outstanding household balances before archiving this flat.");
        }
        if (settlementRepository.countByHouseholdIdAndStatus(householdId,
                com.flatsync.settlement.enums.SettlementStatus.PENDING_CONFIRMATION) > 0) {
            throw new BadRequestException("PENDING_SETTLEMENTS",
                    "Resolve all pending settlement confirmations before archiving this flat.");
        }
        if (expenseRepository.countByHouseholdIdAndStatus(householdId,
                com.flatsync.expense.enums.ExpenseStatus.PENDING_PAYER_CONFIRMATION) > 0) {
            throw new BadRequestException("PENDING_EXPENSES",
                    "Resolve pending payer approvals before archiving this flat.");
        }
    }

    private String formatInr(BigDecimal val) {
        NumberFormat nf = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));
        nf.setMaximumFractionDigits(val.stripTrailingZeros().scale() > 0 ? 2 : 0);
        nf.setMinimumFractionDigits(0);
        return nf.format(val);
    }

    private Map<UUID, String> loadAvatars(List<UUID> uids) {
        Map<UUID, String> map = new HashMap<>();
        if (!uids.isEmpty()) {
            for (UserProfile p : userProfileRepository.findAllByUserIdInWithUser(uids)) {
                if (p.getProfileImageKey() != null && !p.getProfileImageKey().isBlank()) {
                    map.put(p.getUser().getId(), "/api/v1/files/avatars/" + p.getProfileImageKey());
                }
            }
        }
        return map;
    }

    private static class MemberAcc {
        final UUID userId;
        final String name;
        final boolean active;
        BigDecimal net = BigDecimal.ZERO;
        BigDecimal paid = BigDecimal.ZERO;
        BigDecimal share = BigDecimal.ZERO;
        BigDecimal sent = BigDecimal.ZERO;
        BigDecimal received = BigDecimal.ZERO;

        MemberAcc(UUID userId, String name, boolean active) {
            this.userId = userId;
            this.name = name;
            this.active = active;
        }
    }
}
