package com.flatsync.balance.repository;

import com.flatsync.balance.entity.LedgerEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public interface LedgerEntryRepository extends JpaRepository<LedgerEntry, UUID> {

    @Query("""
            SELECT e FROM LedgerEntry e
            JOIN FETCH e.member
            JOIN FETCH e.membership
            WHERE e.household.id = :householdId
            """)
    List<LedgerEntry> findAllByHouseholdIdWithMember(@Param("householdId") UUID householdId);

    @Query("""
            SELECT e FROM LedgerEntry e
            JOIN FETCH e.transaction t
            WHERE e.household.id = :householdId AND e.member.id = :memberId
            ORDER BY e.createdAt DESC
            """)
    List<LedgerEntry> findByHouseholdAndMemberWithTx(
            @Param("householdId") UUID householdId, @Param("memberId") UUID memberId);

    @Query("SELECT COALESCE(SUM(e.signedAmount), 0) FROM LedgerEntry e WHERE e.household.id = :householdId AND e.member.id = :memberId")
    BigDecimal sumNetBalanceForMember(@Param("householdId") UUID householdId, @Param("memberId") UUID memberId);

    List<LedgerEntry> findByTransactionId(UUID transactionId);
}
