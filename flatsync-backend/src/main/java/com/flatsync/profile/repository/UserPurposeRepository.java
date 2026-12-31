package com.flatsync.profile.repository;

import com.flatsync.profile.entity.UserPurpose;
import com.flatsync.profile.entity.UserPurposeId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface UserPurposeRepository extends JpaRepository<UserPurpose, UserPurposeId> {

    @Query("SELECT up FROM UserPurpose up WHERE up.id.userId = :userId")
    List<UserPurpose> findAllByUserId(@Param("userId") UUID userId);

    @Modifying
    @Query("DELETE FROM UserPurpose up WHERE up.id.userId = :userId")
    void deleteAllByUserId(@Param("userId") UUID userId);
}
