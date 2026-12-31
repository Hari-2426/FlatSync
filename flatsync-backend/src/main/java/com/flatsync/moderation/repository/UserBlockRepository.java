package com.flatsync.moderation.repository;

import com.flatsync.moderation.entity.UserBlock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Set;
import java.util.UUID;

public interface UserBlockRepository extends JpaRepository<UserBlock, UUID> {

    @Query("SELECT ub FROM UserBlock ub JOIN FETCH ub.blockedUser WHERE ub.blocker.id = :blockerId ORDER BY ub.createdAt DESC")
    List<UserBlock> findAllByBlockerIdWithUser(@Param("blockerId") UUID blockerId);

    @Query("""
            SELECT CASE WHEN COUNT(ub) > 0 THEN TRUE ELSE FALSE END
            FROM UserBlock ub
            WHERE (ub.blocker.id = :userA AND ub.blockedUser.id = :userB)
               OR (ub.blocker.id = :userB AND ub.blockedUser.id = :userA)
            """)
    boolean isBlockedEitherDirection(@Param("userA") UUID userA, @Param("userB") UUID userB);

    @Query("""
            SELECT CASE WHEN ub.blocker.id = :viewerId THEN ub.blockedUser.id ELSE ub.blocker.id END
            FROM UserBlock ub
            WHERE ub.blocker.id = :viewerId OR ub.blockedUser.id = :viewerId
            """)
    Set<UUID> findAllBlockedPeerIds(@Param("viewerId") UUID viewerId);

    @Modifying
    @Query("DELETE FROM UserBlock ub WHERE ub.blocker.id = :blockerId AND ub.blockedUser.id = :blockedUserId")
    int deleteByBlockerAndBlocked(@Param("blockerId") UUID blockerId, @Param("blockedUserId") UUID blockedUserId);

    @Modifying
    @Query(value = """
            INSERT INTO user_blocks (id, blocker_id, blocked_user_id, created_at)
            VALUES (:id, :blockerId, :blockedUserId, NOW())
            ON CONFLICT (blocker_id, blocked_user_id) DO NOTHING
            """, nativeQuery = true)
    void insertIgnore(@Param("id") UUID id, @Param("blockerId") UUID blockerId, @Param("blockedUserId") UUID blockedUserId);
}
