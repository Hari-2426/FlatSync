package com.flatsync.profile.repository;

import com.flatsync.profile.entity.UserProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserProfileRepository extends JpaRepository<UserProfile, UUID> {

    Optional<UserProfile> findByUserId(UUID userId);

    @Query("SELECT p FROM UserProfile p JOIN FETCH p.user WHERE p.user.id = :userId")
    Optional<UserProfile> findByUserIdWithUser(@Param("userId") UUID userId);

    @Query("SELECT p FROM UserProfile p JOIN FETCH p.user WHERE p.user.id IN :userIds")
    List<UserProfile> findAllByUserIdInWithUser(@Param("userIds") List<UUID> userIds);
}
