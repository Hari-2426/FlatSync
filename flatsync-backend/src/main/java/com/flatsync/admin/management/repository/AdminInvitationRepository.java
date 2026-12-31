package com.flatsync.admin.management.repository;

import com.flatsync.admin.management.entity.AdminInvitation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AdminInvitationRepository extends JpaRepository<AdminInvitation, UUID> {

    @Query("SELECT i FROM AdminInvitation i JOIN FETCH i.administrator JOIN FETCH i.invitedBy WHERE i.tokenHash = :hash")
    Optional<AdminInvitation> findByTokenHashWithDetails(@Param("hash") String hash);

    @Query("SELECT i FROM AdminInvitation i JOIN FETCH i.administrator JOIN FETCH i.invitedBy WHERE i.administrator.id = :adminId AND i.status = 'PENDING'")
    Optional<AdminInvitation> findPendingByAdminId(@Param("adminId") UUID adminId);

    @Query("SELECT i FROM AdminInvitation i JOIN FETCH i.administrator JOIN FETCH i.invitedBy WHERE i.status = 'PENDING' AND i.expiresAt <= :threshold ORDER BY i.expiresAt ASC")
    List<AdminInvitation> findPendingExpiringBefore(@Param("threshold") Instant threshold);

    @Modifying
    @Query("UPDATE AdminInvitation i SET i.status = 'REVOKED', i.revokedAt = :now WHERE i.administrator.id = :adminId AND i.status = 'PENDING'")
    int revokePendingForAdmin(@Param("adminId") UUID adminId, @Param("now") Instant now);
}
