package com.flatsync.balance.repository;

import com.flatsync.balance.entity.LedgerTransaction;
import com.flatsync.balance.enums.LedgerSourceType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface LedgerTransactionRepository extends JpaRepository<LedgerTransaction, UUID> {
    Optional<LedgerTransaction> findByIdempotencyKey(String idempotencyKey);
    Optional<LedgerTransaction> findTopBySourceTypeAndSourceIdOrderBySourceRevisionDesc(
            LedgerSourceType sourceType, UUID sourceId);
}
