package com.flatsync.user.repository;

import com.flatsync.user.entity.User;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM User u WHERE u.email = :email")
    Optional<User> findByEmailForUpdate(@Param("email") String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM User u WHERE u.id = :id")
    Optional<User> findByIdForUpdate(@Param("id") UUID id);

    boolean existsByRole(com.flatsync.user.enums.Role role);

    long countByRole(com.flatsync.user.enums.Role role);

    long countByRoleAndAccountStatus(com.flatsync.user.enums.Role role, com.flatsync.user.enums.AccountStatus status);

    @Query("SELECT u FROM User u WHERE u.role = 'USER' AND u.accountStatus = 'SUSPENDED' AND u.suspendedUntil IS NOT NULL AND u.suspendedUntil <= :now")
    java.util.List<User> findExpiredSuspensions(@Param("now") java.time.Instant now);

    @Query("SELECT u FROM User u WHERE u.role IN ('ADMIN', 'SUPER_ADMIN') AND u.accountStatus = 'ACTIVE'")
    java.util.List<User> findActiveAdministrators();
}
