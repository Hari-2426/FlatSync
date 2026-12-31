package com.flatsync.savedflatmate.repository;

import com.flatsync.savedflatmate.entity.SavedFlatmate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Set;
import java.util.UUID;

public interface SavedFlatmateRepository extends JpaRepository<SavedFlatmate, UUID> {

    boolean existsByUserIdAndSavedUserId(UUID userId, UUID savedUserId);

    @Query("SELECT sf.savedUser.id FROM SavedFlatmate sf WHERE sf.user.id = :userId AND sf.savedUser.id IN :targetIds")
    Set<UUID> findSavedUserIdsIn(@Param("userId") UUID userId, @Param("targetIds") List<UUID> targetIds);

    @Query("SELECT sf.savedUser.id FROM SavedFlatmate sf WHERE sf.user.id = :userId")
    Set<UUID> findAllSavedUserIds(@Param("userId") UUID userId);

    @Query(
            value = """
                    SELECT sf FROM SavedFlatmate sf
                    JOIN FETCH sf.savedUser su
                    WHERE sf.user.id = :userId
                      AND su.accountStatus = com.flatsync.user.enums.AccountStatus.ACTIVE
                      AND NOT EXISTS (
                          SELECT 1 FROM UserBlock ub
                          WHERE (ub.blocker.id = :userId AND ub.blockedUser.id = su.id)
                             OR (ub.blocker.id = su.id AND ub.blockedUser.id = :userId)
                      )
                    ORDER BY sf.createdAt DESC
                    """,
            countQuery = """
                    SELECT COUNT(sf) FROM SavedFlatmate sf
                    JOIN sf.savedUser su
                    WHERE sf.user.id = :userId
                      AND su.accountStatus = com.flatsync.user.enums.AccountStatus.ACTIVE
                      AND NOT EXISTS (
                          SELECT 1 FROM UserBlock ub
                          WHERE (ub.blocker.id = :userId AND ub.blockedUser.id = su.id)
                             OR (ub.blocker.id = su.id AND ub.blockedUser.id = :userId)
                      )
                    """
    )
    Page<SavedFlatmate> findActiveSavedByUserId(@Param("userId") UUID userId, Pageable pageable);

    @Modifying
    @Query("DELETE FROM SavedFlatmate sf WHERE sf.user.id = :userId AND sf.savedUser.id = :targetId")
    int deleteByUserIdAndSavedUserId(@Param("userId") UUID userId, @Param("targetId") UUID targetId);

    @Modifying
    @Query("""
            DELETE FROM SavedFlatmate sf
            WHERE (sf.user.id = :userA AND sf.savedUser.id = :userB)
               OR (sf.user.id = :userB AND sf.savedUser.id = :userA)
            """)
    void deleteBothDirections(@Param("userA") UUID userA, @Param("userB") UUID userB);

    @Modifying
    @Query(value = """
            INSERT INTO saved_flatmates (id, user_id, saved_user_id, created_at)
            VALUES (:id, :userId, :targetId, NOW())
            ON CONFLICT (user_id, saved_user_id) DO NOTHING
            """, nativeQuery = true)
    void insertIgnore(@Param("id") UUID id, @Param("userId") UUID userId, @Param("targetId") UUID targetId);
}
