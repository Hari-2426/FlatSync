package com.flatsync.expense.repository;

import com.flatsync.expense.entity.ExpenseSplit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface ExpenseSplitRepository extends JpaRepository<ExpenseSplit, UUID> {

    @Query("""
            SELECT s FROM ExpenseSplit s
            JOIN FETCH s.member
            JOIN FETCH s.membership
            WHERE s.expense.id = :expenseId
            ORDER BY s.member.id ASC
            """)
    List<ExpenseSplit> findByExpenseIdWithMember(@Param("expenseId") UUID expenseId);

    @Query("""
            SELECT s FROM ExpenseSplit s
            JOIN FETCH s.member
            JOIN FETCH s.membership
            WHERE s.expense.id IN :expenseIds
            ORDER BY s.expense.id, s.member.id ASC
            """)
    List<ExpenseSplit> findByExpenseIdInWithMember(@Param("expenseIds") Collection<UUID> expenseIds);

    void deleteByExpenseId(UUID expenseId);
}
