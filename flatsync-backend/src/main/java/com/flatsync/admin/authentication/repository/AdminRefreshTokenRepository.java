package com.flatsync.admin.authentication.repository;

import com.flatsync.admin.authentication.entity.AdminRefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface AdminRefreshTokenRepository extends JpaRepository<AdminRefreshToken, UUID> {

    @Query("SELECT r FROM AdminRefreshToken r JOIN FETCH r.administrator JOIN FETCH r.session WHERE r.tokenHash = :hash")
    Optional<AdminRefreshToken> findByTokenHashWithAdmin(@Param("hash") String hash);

    @Modifying
    @Query("UPDATE AdminRefreshToken r SET r.revokedAt = :now WHERE r.administrator.id = :adminId AND r.revokedAt IS NULL")
    int revokeAllForAdmin(@Param("adminId") UUID adminId, @Param("now") Instant now);

    @Modifying
    @Query("UPDATE AdminRefreshToken r SET r.revokedAt = :now WHERE r.session.id = :sessionId AND r.revokedAt IS NULL")
    int revokeAllForSession(@Param("sessionId") UUID sessionId, @Param("now") Instant now);
}
