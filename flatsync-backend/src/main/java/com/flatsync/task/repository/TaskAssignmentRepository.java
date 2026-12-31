package com.flatsync.task.repository;

import com.flatsync.task.entity.TaskAssignment;
import com.flatsync.task.enums.AssignmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TaskAssignmentRepository extends JpaRepository<TaskAssignment, UUID> {

    @Query("""
            SELECT a FROM TaskAssignment a
            JOIN FETCH a.membership m
            JOIN FETCH m.user
            WHERE a.task.id = :taskId AND a.status = 'ACTIVE'
            """)
    Optional<TaskAssignment> findActiveByTaskIdWithUser(@Param("taskId") UUID taskId);

    @Query("""
            SELECT a FROM TaskAssignment a
            JOIN FETCH a.membership m
            JOIN FETCH m.user
            WHERE a.task.id IN :taskIds AND a.status = 'ACTIVE'
            """)
    List<TaskAssignment> findActiveByTaskIdInWithUser(@Param("taskIds") Collection<UUID> taskIds);

    @Query("""
            SELECT a FROM TaskAssignment a
            JOIN FETCH a.task t
            JOIN FETCH a.membership m
            JOIN FETCH m.user
            WHERE a.membership.id = :membershipId
              AND a.status = 'ACTIVE'
              AND t.deletedAt IS NULL
              AND t.status IN ('PENDING', 'IN_PROGRESS')
            """)
    List<TaskAssignment> findActiveIncompleteByMembershipId(@Param("membershipId") UUID membershipId);

    @Query("""
            SELECT a FROM TaskAssignment a
            JOIN FETCH a.membership m
            JOIN FETCH m.user
            LEFT JOIN FETCH a.assignedBy
            WHERE a.task.id = :taskId
            ORDER BY a.assignedAt DESC
            """)
    List<TaskAssignment> findHistoryByTaskId(@Param("taskId") UUID taskId);

    boolean existsByTaskIdAndStatus(UUID taskId, AssignmentStatus status);
}
