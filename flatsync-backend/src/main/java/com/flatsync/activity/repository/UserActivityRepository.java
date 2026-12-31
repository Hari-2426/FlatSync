package com.flatsync.activity.repository;

import com.flatsync.activity.entity.UserActivity;
import com.flatsync.activity.enums.ActivityType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.UUID;

public interface UserActivityRepository extends JpaRepository<UserActivity, UUID> {

    Page<UserActivity> findByUserIdOrderByCreatedAtDesc(UUID userId, Pageable pageable);

    boolean existsByUserIdAndActivityTypeAndReferenceIdAndCreatedAtAfter(
            UUID userId,
            ActivityType activityType,
            UUID referenceId,
            Instant after
    );
}
