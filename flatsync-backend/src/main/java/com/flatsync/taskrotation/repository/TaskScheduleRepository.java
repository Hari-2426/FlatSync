package com.flatsync.taskrotation.repository;

import com.flatsync.taskrotation.entity.TaskSchedule;
import com.flatsync.taskrotation.enums.ScheduleStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TaskScheduleRepository extends JpaRepository<TaskSchedule, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM TaskSchedule s WHERE s.id = :id")
    Optional<TaskSchedule> findByIdForUpdate(@Param("id") UUID id);

    @Query("""
            SELECT s FROM TaskSchedule s
            JOIN FETCH s.household
            JOIN FETCH s.createdBy
            LEFT JOIN FETCH s.fixedMember fm
            LEFT JOIN FETCH fm.user
            WHERE s.id = :id
            """)
    Optional<TaskSchedule> findByIdWithDetails(@Param("id") UUID id);

    @Query("""
            SELECT s FROM TaskSchedule s
            JOIN FETCH s.createdBy
            LEFT JOIN FETCH s.fixedMember fm
            LEFT JOIN FETCH fm.user
            WHERE s.household.id = :householdId
            ORDER BY CASE WHEN s.status = 'ACTIVE' THEN 0 WHEN s.status = 'PAUSED' THEN 1 ELSE 2 END,
                     s.createdAt DESC
            """)
    List<TaskSchedule> findAllByHouseholdId(@Param("householdId") UUID householdId);

    @Query("""
            SELECT s.id FROM TaskSchedule s
            JOIN s.household h
            WHERE s.status = 'ACTIVE'
              AND h.status = 'ACTIVE'
              AND s.nextOccurrenceAt IS NOT NULL
              AND s.nextOccurrenceAt <= :windowEnd
            ORDER BY s.nextOccurrenceAt ASC
            """)
    List<UUID> findDueActiveScheduleIds(@Param("windowEnd") Instant windowEnd);

    List<TaskSchedule> findByHouseholdIdAndStatus(UUID householdId, ScheduleStatus status);
}
