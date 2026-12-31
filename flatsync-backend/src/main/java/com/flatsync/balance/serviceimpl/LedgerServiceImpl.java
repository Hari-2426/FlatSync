package com.flatsync.balance.serviceimpl;

import com.flatsync.balance.entity.LedgerEntry;
import com.flatsync.balance.entity.LedgerTransaction;
import com.flatsync.balance.enums.LedgerEntryType;
import com.flatsync.balance.enums.LedgerSourceType;
import com.flatsync.balance.repository.LedgerEntryRepository;
import com.flatsync.balance.repository.LedgerTransactionRepository;
import com.flatsync.balance.service.LedgerService;
import com.flatsync.household.entity.Household;
import com.flatsync.household.entity.HouseholdMember;
import com.flatsync.household.repository.HouseholdMemberRepository;
import com.flatsync.household.repository.HouseholdRepository;
import com.flatsync.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class LedgerServiceImpl implements LedgerService {

    private final LedgerTransactionRepository txRepository;
    private final LedgerEntryRepository entryRepository;
    private final HouseholdRepository householdRepository;
    private final HouseholdMemberRepository memberRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional
    public LedgerTransaction postBalancedTransaction(
            UUID householdId,
            LedgerSourceType sourceType,
            UUID sourceId,
            int sourceRevision,
            UUID reversalOfTxId,
            String idempotencyKey,
            List<EntrySpec> entries
    ) {
        Optional<LedgerTransaction> existing = txRepository.findByIdempotencyKey(idempotencyKey);
        if (existing.isPresent()) {
            return existing.get();
        }
        if (entries == null || entries.isEmpty()) {
            throw new IllegalStateException("Ledger transaction must contain entries.");
        }

        // Strict double-entry ZERO-SUM invariant check
        BigDecimal sum = BigDecimal.ZERO.setScale(2, RoundingMode.UNNECESSARY);
        for (EntrySpec e : entries) {
            sum = sum.add(e.signedAmount().setScale(2, RoundingMode.UNNECESSARY));
        }
        if (sum.compareTo(BigDecimal.ZERO) != 0) {
            throw new IllegalStateException("Unbalanced ledger transaction rejected (sum=" + sum + ").");
        }

        Household householdRef = householdRepository.getReferenceById(householdId);
        LedgerTransaction reversalRef = reversalOfTxId != null ? txRepository.getReferenceById(reversalOfTxId) : null;

        LedgerTransaction tx = txRepository.saveAndFlush(LedgerTransaction.builder()
                .household(householdRef)
                .sourceType(sourceType)
                .sourceId(sourceId)
                .sourceRevision(sourceRevision)
                .reversalOf(reversalRef)
                .idempotencyKey(idempotencyKey)
                .build());

        for (EntrySpec spec : entries) {
            BigDecimal amt = spec.signedAmount().setScale(2, RoundingMode.UNNECESSARY);
            if (amt.compareTo(BigDecimal.ZERO) == 0) continue;
            HouseholdMember mRef = memberRepository.getReferenceById(spec.membershipId());
            entryRepository.save(LedgerEntry.builder()
                    .transaction(tx)
                    .household(householdRef)
                    .member(userRepository.getReferenceById(spec.userId()))
                    .membership(mRef)
                    .signedAmount(amt)
                    .entryType(spec.entryType())
                    .build());
        }
        entryRepository.flush();
        return tx;
    }

    @Override
    @Transactional
    public LedgerTransaction reverseTransaction(
            UUID householdId,
            UUID originalTxId,
            LedgerSourceType reversalSourceType,
            UUID sourceId,
            int sourceRevision,
            String idempotencyKey
    ) {
        Optional<LedgerTransaction> existing = txRepository.findByIdempotencyKey(idempotencyKey);
        if (existing.isPresent()) {
            return existing.get();
        }
        List<LedgerEntry> orig = entryRepository.findByTransactionId(originalTxId);
        LedgerEntryType revEntryType = reversalSourceType == LedgerSourceType.SETTLEMENT_CORRECTION
                ? LedgerEntryType.SETTLEMENT_CORRECTION
                : LedgerEntryType.EXPENSE_REVERSAL;

        List<EntrySpec> reversed = orig.stream()
                .map(e -> new EntrySpec(
                        e.getMember().getId(),
                        e.getMembership().getId(),
                        e.getSignedAmount().negate(),
                        revEntryType))
                .toList();

        return postBalancedTransaction(
                householdId, reversalSourceType, sourceId, sourceRevision,
                originalTxId, idempotencyKey, reversed
        );
    }
}
