package com.flatsync.moderation.repository;

import com.flatsync.moderation.entity.UserReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.UUID;

public interface UserReportRepository extends JpaRepository<UserReport, UUID> {

    @Query("SELECT COUNT(r) FROM UserReport r WHERE r.reporter.id = :reporterId AND r.createdAt > :since")
    long countRecentByReporter(@Param("reporterId") UUID reporterId, @Param("since") Instant since);

    boolean existsByReporterIdAndReportedUserIdAndCreatedAtAfter(
            UUID reporterId,
            UUID reportedUserId,
            Instant after
    );
}
