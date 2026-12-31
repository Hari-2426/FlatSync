package com.flatsync.authentication.repository;

import com.flatsync.authentication.entity.AuthSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface AuthSessionRepository extends JpaRepository<AuthSession, UUID> {

    @Query("SELECT s FROM AuthSession s JOIN FETCH s.user WHERE s.sessionTokenHash = :tokenHash")
    Optional<AuthSession> findBySessionTokenHashWithUser(@Param("tokenHash") String tokenHash);

    @Modifying
    @Query("""
            UPDATE AuthSession s
            SET s.revokedAt = :now
            WHERE s.sessionTokenHash = :tokenHash
              AND s.revokedAt IS NULL
            """)
    int revokeByTokenHash(@Param("tokenHash") String tokenHash, @Param("now") Instant now);

    @Modifying
    @Query("""
            UPDATE AuthSession s
            SET s.revokedAt = :now
            WHERE s.user.id = :userId
              AND s.revokedAt IS NULL
            """)
    int revokeAllActiveByUserId(@Param("userId") UUID userId, @Param("now") Instant now);

    @Modifying
    @Query("""
            UPDATE AuthSession s
            SET s.lastSeenAt = :now
            WHERE s.id = :sessionId
            """)
    int touchLastSeen(@Param("sessionId") UUID sessionId, @Param("now") Instant now);
}
