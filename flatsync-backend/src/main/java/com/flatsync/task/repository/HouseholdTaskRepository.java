package com.flatsync.task.repository;

import com.flatsync.task.entity.HouseholdTask;
import com.flatsync.task.enums.TaskStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface HouseholdTaskRepository extends JpaRepository<HouseholdTask, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM HouseholdTask t WHERE t.id = :id AND t.deletedAt IS NULL")
    Optional<HouseholdTask> findByIdForUpdate(@Param("id") UUID id);

    @Query("""
            SELECT t FROM HouseholdTask t
            JOIN FETCH t.household
            JOIN FETCH t.createdBy
            LEFT JOIN FETCH t.completedBy
            LEFT JOIN FETCH t.schedule
            WHERE t.id = :id AND t.deletedAt IS NULL
            """)
    Optional<HouseholdTask> findByIdWithDetails(@Param("id") UUID id);

    @Query("""
            SELECT t FROM HouseholdTask t
            JOIN FETCH t.createdBy
            LEFT JOIN FETCH t.completedBy
            LEFT JOIN FETCH t.schedule
            WHERE t.household.id = :householdId
              AND t.deletedAt IS NULL
            ORDER BY CASE WHEN t.dueAt IS NULL THEN 1 ELSE 0 END, t.dueAt ASC, t.createdAt DESC
            """)
    List<HouseholdTask> findAllByHouseholdId(@Param("householdId") UUID householdId);

    @Query("""
            SELECT t FROM HouseholdTask t
            JOIN FETCH t.createdBy
            LEFT JOIN FETCH t.completedBy
            LEFT JOIN FETCH t.schedule
            WHERE t.household.id = :householdId
              AND t.deletedAt IS NULL
              AND t.dueAt >= :from AND t.dueAt < :to
            ORDER BY t.dueAt ASC, t.createdAt ASC
            """)
    List<HouseholdTask> findByHouseholdIdAndDueBetween(
            @Param("householdId") UUID householdId,
            @Param("from") Instant from,
            @Param("to") Instant to
    );

    @Query("""
            SELECT t FROM HouseholdTask t
            WHERE t.schedule.id = :scheduleId
              AND t.deletedAt IS NULL
              AND t.status IN :statuses
              AND t.scheduledOccurrenceAt >= :from
            """)
    List<HouseholdTask> findFutureOccurrencesForSchedule(
            @Param("scheduleId") UUID scheduleId,
            @Param("statuses") Collection<TaskStatus> statuses,
            @Param("from") Instant from
    );

    boolean existsByScheduleIdAndScheduledOccurrenceAt(UUID scheduleId, Instant scheduledOccurrenceAt);
}
