package com.flatsync.expense.repository;

import com.flatsync.expense.entity.Expense;
import com.flatsync.expense.enums.ExpenseStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ExpenseRepository extends JpaRepository<Expense, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM Expense e WHERE e.id = :id")
    Optional<Expense> findByIdForUpdate(@Param("id") UUID id);

    @Query("""
            SELECT e FROM Expense e
            JOIN FETCH e.household
            JOIN FETCH e.createdBy
            JOIN FETCH e.paidBy
            WHERE e.id = :id
            """)
    Optional<Expense> findByIdWithUsers(@Param("id") UUID id);

    @Query("""
            SELECT e FROM Expense e
            JOIN FETCH e.createdBy
            JOIN FETCH e.paidBy
            WHERE e.household.id = :householdId
            ORDER BY e.expenseDate DESC, e.createdAt DESC, e.id DESC
            """)
    List<Expense> findAllByHouseholdId(@Param("householdId") UUID householdId);

    @Query("""
            SELECT e FROM Expense e
            JOIN FETCH e.createdBy
            JOIN FETCH e.paidBy
            WHERE e.household.id = :householdId
              AND e.status = :status
              AND e.expenseDate >= :from AND e.expenseDate <= :to
            ORDER BY e.expenseDate DESC, e.createdAt DESC
            """)
    List<Expense> findByHouseholdAndStatusAndDateBetween(
            @Param("householdId") UUID householdId,
            @Param("status") ExpenseStatus status,
            @Param("from") LocalDate from,
            @Param("to") LocalDate to
    );

    Optional<Expense> findByHouseholdIdAndCreatedByIdAndIdempotencyKey(
            UUID householdId, UUID createdById, String idempotencyKey);

    long countByHouseholdIdAndStatus(UUID householdId, ExpenseStatus status);

    @Query("""
            SELECT COUNT(e) FROM Expense e
            WHERE e.household.id = :householdId
              AND e.status = 'PENDING_PAYER_CONFIRMATION'
              AND (e.paidBy.id = :userId OR e.createdBy.id = :userId)
            """)
    long countPendingPayerApprovalsForUser(@Param("householdId") UUID householdId, @Param("userId") UUID userId);
}
