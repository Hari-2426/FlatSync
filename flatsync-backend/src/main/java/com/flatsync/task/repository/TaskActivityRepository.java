package com.flatsync.task.repository;

import com.flatsync.task.entity.TaskActivity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface TaskActivityRepository extends JpaRepository<TaskActivity, UUID> {

    @Query("""
            SELECT a FROM TaskActivity a
            LEFT JOIN FETCH a.actor
            WHERE a.task.id = :taskId
            ORDER BY a.createdAt DESC, a.id DESC
            """)
    List<TaskActivity> findByTaskIdWithActor(@Param("taskId") UUID taskId, Pageable pageable);

    @Query("""
            SELECT a FROM TaskActivity a
            LEFT JOIN FETCH a.actor
            JOIN FETCH a.task t
            WHERE a.household.id = :householdId
            ORDER BY a.createdAt DESC, a.id DESC
            """)
    List<TaskActivity> findByHouseholdIdWithActor(@Param("householdId") UUID householdId, Pageable pageable);
}
