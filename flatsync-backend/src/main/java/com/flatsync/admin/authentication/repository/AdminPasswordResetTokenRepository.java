package com.flatsync.admin.authentication.repository;

import com.flatsync.admin.authentication.entity.AdminPasswordResetToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface AdminPasswordResetTokenRepository extends JpaRepository<AdminPasswordResetToken, UUID> {

    @Query("SELECT t FROM AdminPasswordResetToken t JOIN FETCH t.administrator WHERE t.tokenHash = :hash")
    Optional<AdminPasswordResetToken> findByTokenHashWithAdmin(@Param("hash") String hash);

    @Modifying
    @Query("UPDATE AdminPasswordResetToken t SET t.consumedAt = :now WHERE t.administrator.id = :adminId AND t.consumedAt IS NULL")
    int invalidateAllForAdmin(@Param("adminId") UUID adminId, @Param("now") Instant now);
}
