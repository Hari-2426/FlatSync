package com.flatsync.balance.service;

import com.flatsync.balance.entity.LedgerTransaction;
import com.flatsync.balance.enums.LedgerEntryType;
import com.flatsync.balance.enums.LedgerSourceType;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public interface LedgerService {

    record EntrySpec(UUID userId, UUID membershipId, BigDecimal signedAmount, LedgerEntryType entryType) {}

    LedgerTransaction postBalancedTransaction(
            UUID householdId,
            LedgerSourceType sourceType,
            UUID sourceId,
            int sourceRevision,
            UUID reversalOfTxId,
            String idempotencyKey,
            List<EntrySpec> entries
    );

    LedgerTransaction reverseTransaction(
            UUID householdId,
            UUID originalTxId,
            LedgerSourceType reversalSourceType,
            UUID sourceId,
            int sourceRevision,
            String idempotencyKey
    );
}
