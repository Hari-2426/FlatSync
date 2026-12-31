package com.flatsync.admin.moderation.repository;

import com.flatsync.admin.moderation.entity.ModerationCase;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ModerationCaseRepository extends JpaRepository<ModerationCase, UUID> {
    Optional<ModerationCase> findByReportId(UUID reportId);
}
