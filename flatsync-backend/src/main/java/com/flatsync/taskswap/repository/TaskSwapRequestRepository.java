package com.flatsync.taskswap.repository;

import com.flatsync.taskswap.entity.TaskSwapRequest;
import com.flatsync.taskswap.enums.TaskSwapStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TaskSwapRequestRepository extends JpaRepository<TaskSwapRequest, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM TaskSwapRequest s WHERE s.id = :id")
    Optional<TaskSwapRequest> findByIdForUpdate(@Param("id") UUID id);

    @Query("""
            SELECT s FROM TaskSwapRequest s
            JOIN FETCH s.requester
            JOIN FETCH s.recipient
            JOIN FETCH s.offeredTask
            JOIN FETCH s.requestedTask
            WHERE s.household.id = :householdId
              AND (s.requester.id = :userId OR s.recipient.id = :userId)
            ORDER BY s.createdAt DESC
            """)
    List<TaskSwapRequest> findForUserInHousehold(@Param("householdId") UUID householdId, @Param("userId") UUID userId);

    @Query("""
            SELECT COUNT(s) > 0 FROM TaskSwapRequest s
            WHERE s.status = 'PENDING'
              AND (s.offeredTask.id = :taskId OR s.requestedTask.id = :taskId)
            """)
    boolean existsPendingForTask(@Param("taskId") UUID taskId);

    @Modifying
    @Query("""
            UPDATE TaskSwapRequest s SET s.status = 'CANCELLED', s.respondedAt = :now
            WHERE s.household.id = :householdId
              AND s.status = 'PENDING'
              AND (s.requester.id = :userId OR s.recipient.id = :userId)
            """)
    int cancelPendingForUser(@Param("householdId") UUID householdId, @Param("userId") UUID userId, @Param("now") Instant now);

    @Modifying
    @Query("""
            UPDATE TaskSwapRequest s SET s.status = 'CANCELLED', s.respondedAt = :now
            WHERE s.household.id = :householdId AND s.status = 'PENDING'
            """)
    int cancelAllPendingForHousehold(@Param("householdId") UUID householdId, @Param("now") Instant now);

    @Modifying
    @Query("""
            UPDATE TaskSwapRequest s SET s.status = 'EXPIRED', s.respondedAt = :now
            WHERE s.status = 'PENDING' AND s.expiresAt <= :now
            """)
    int expireStalePendingSwaps(@Param("now") Instant now);

    List<TaskSwapRequest> findByHouseholdIdAndStatus(UUID householdId, TaskSwapStatus status);
}
