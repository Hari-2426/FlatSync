package com.flatsync.taskrotation.repository;

import com.flatsync.taskrotation.entity.TaskReminder;
import com.flatsync.taskrotation.enums.ReminderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface TaskReminderRepository extends JpaRepository<TaskReminder, UUID> {

    @Query("""
            SELECT r FROM TaskReminder r
            JOIN FETCH r.task t
            JOIN FETCH t.household h
            JOIN FETCH r.membership m
            JOIN FETCH m.user u
            WHERE r.status = 'PENDING'
              AND r.scheduledAt <= :now
            ORDER BY r.scheduledAt ASC
            """)
    List<TaskReminder> findDuePendingReminders(@Param("now") Instant now);

    boolean existsByDedupKey(String dedupKey);

    @Modifying
    @Query("UPDATE TaskReminder r SET r.status = :newStatus WHERE r.task.id = :taskId AND r.status = 'PENDING'")
    int cancelPendingByTaskId(@Param("taskId") UUID taskId, @Param("newStatus") ReminderStatus newStatus);

    @Modifying
    @Query("UPDATE TaskReminder r SET r.status = 'CANCELLED' WHERE r.membership.id = :membershipId AND r.status = 'PENDING'")
    int cancelPendingByMembershipId(@Param("membershipId") UUID membershipId);

    @Modifying
    @Query("""
            UPDATE TaskReminder r SET r.status = 'CANCELLED'
            WHERE r.status = 'PENDING'
              AND r.task.id IN (SELECT t.id FROM HouseholdTask t WHERE t.household.id = :householdId)
            """)
    int cancelPendingByHouseholdId(@Param("householdId") UUID householdId);
}
