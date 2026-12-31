package com.flatsync.admin.authentication.repository;

import com.flatsync.admin.authentication.entity.AdminSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AdminSessionRepository extends JpaRepository<AdminSession, UUID> {

    @Query("SELECT s FROM AdminSession s JOIN FETCH s.administrator WHERE s.sessionHash = :hash")
    Optional<AdminSession> findBySessionHashWithAdmin(@Param("hash") String hash);

    @Query("SELECT s FROM AdminSession s WHERE s.administrator.id = :adminId AND s.revokedAt IS NULL AND s.expiresAt > :now ORDER BY s.lastSeenAt DESC")
    List<AdminSession> findActiveByAdminId(@Param("adminId") UUID adminId, @Param("now") Instant now);

    @Modifying
    @Query("UPDATE AdminSession s SET s.revokedAt = :now, s.revocationReason = :reason WHERE s.administrator.id = :adminId AND s.revokedAt IS NULL")
    int revokeAllForAdmin(@Param("adminId") UUID adminId, @Param("now") Instant now, @Param("reason") String reason);

    @Modifying
    @Query("UPDATE AdminSession s SET s.revokedAt = :now, s.revocationReason = :reason WHERE s.administrator.id = :adminId AND s.id <> :keepSessionId AND s.revokedAt IS NULL")
    int revokeOthersForAdmin(@Param("adminId") UUID adminId, @Param("keepSessionId") UUID keepSessionId, @Param("now") Instant now, @Param("reason") String reason);
}
