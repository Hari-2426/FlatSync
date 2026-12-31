package com.flatsync.settlement.repository;

import com.flatsync.settlement.entity.SettlementActivity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface SettlementActivityRepository extends JpaRepository<SettlementActivity, UUID> {

    @Query("""
            SELECT a FROM SettlementActivity a
            LEFT JOIN FETCH a.actor
            WHERE a.settlement.id = :settlementId
            ORDER BY a.createdAt DESC
            """)
    List<SettlementActivity> findBySettlementIdWithActor(@Param("settlementId") UUID settlementId);
}
