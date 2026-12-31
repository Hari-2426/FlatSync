package com.flatsync.preference.repository;

import com.flatsync.preference.entity.LifestylePreference;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LifestylePreferenceRepository extends JpaRepository<LifestylePreference, UUID> {

    Optional<LifestylePreference> findByUserId(UUID userId);

    @org.springframework.data.jpa.repository.Query("SELECT lp FROM LifestylePreference lp WHERE lp.user.id IN :userIds")
    List<LifestylePreference> findAllByUserIdIn(@org.springframework.data.repository.query.Param("userIds") List<UUID> userIds);
}
