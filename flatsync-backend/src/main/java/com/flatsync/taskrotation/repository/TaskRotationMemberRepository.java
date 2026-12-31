package com.flatsync.taskrotation.repository;

import com.flatsync.taskrotation.entity.TaskRotationMember;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface TaskRotationMemberRepository extends JpaRepository<TaskRotationMember, UUID> {

    @Query("""
            SELECT r FROM TaskRotationMember r
            JOIN FETCH r.membership m
            JOIN FETCH m.user
            WHERE r.schedule.id = :scheduleId
            ORDER BY r.rotationOrder ASC
            """)
    List<TaskRotationMember> findByScheduleIdOrdered(@Param("scheduleId") UUID scheduleId);

    @Query("""
            SELECT r FROM TaskRotationMember r
            JOIN FETCH r.membership m
            JOIN FETCH m.user
            WHERE r.schedule.id IN :scheduleIds
            ORDER BY r.schedule.id, r.rotationOrder ASC
            """)
    List<TaskRotationMember> findByScheduleIdInOrdered(@Param("scheduleIds") Collection<UUID> scheduleIds);

    List<TaskRotationMember> findByMembershipIdAndActiveTrue(UUID membershipId);

    void deleteByScheduleId(UUID scheduleId);
}
