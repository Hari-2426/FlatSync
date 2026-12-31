package com.flatsync.integration.otp.repository;

import com.flatsync.integration.otp.entity.Otp;
import com.flatsync.integration.otp.enums.OtpPurpose;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface OtpRepository extends JpaRepository<Otp, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT o FROM Otp o
            WHERE o.user.id = :userId
              AND o.purpose = :purpose
              AND o.consumedAt IS NULL
            ORDER BY o.createdAt DESC
            LIMIT 1
            """)
    Optional<Otp> findLatestActiveForUpdate(@Param("userId") UUID userId, @Param("purpose") OtpPurpose purpose);

    Optional<Otp> findTopByUserIdAndPurposeOrderByCreatedAtDesc(UUID userId, OtpPurpose purpose);

    @Modifying
    @Query("""
            UPDATE Otp o
            SET o.consumedAt = :now
            WHERE o.user.id = :userId
              AND o.purpose = :purpose
              AND o.consumedAt IS NULL
            """)
    int consumeAllActiveByUserAndPurpose(
            @Param("userId") UUID userId,
            @Param("purpose") OtpPurpose purpose,
            @Param("now") Instant now
    );
}
