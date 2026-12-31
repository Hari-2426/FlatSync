package com.flatsync.expense.repository;

import com.flatsync.expense.entity.ExpenseRevision;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface ExpenseRevisionRepository extends JpaRepository<ExpenseRevision, UUID> {

    @Query("""
            SELECT r FROM ExpenseRevision r
            JOIN FETCH r.changedBy
            WHERE r.expense.id = :expenseId
            ORDER BY r.revisionNumber DESC
            """)
    List<ExpenseRevision> findByExpenseIdDesc(@Param("expenseId") UUID expenseId);

    @Query("SELECT COALESCE(MAX(r.revisionNumber), 0) FROM ExpenseRevision r WHERE r.expense.id = :expenseId")
    int findMaxRevisionNumber(@Param("expenseId") UUID expenseId);
}
