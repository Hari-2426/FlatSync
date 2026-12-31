package com.flatsync.household.repository;

import com.flatsync.household.entity.HouseholdRule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface HouseholdRuleRepository extends JpaRepository<HouseholdRule, UUID> {

    List<HouseholdRule> findAllByHouseholdIdOrderByRuleTypeAscCreatedAtAsc(UUID householdId);

    void deleteAllByHouseholdId(UUID householdId);
}
