package com.flatsync.household.event;

import java.util.UUID;

public record HouseholdMemberDepartedEvent(
        UUID householdId,
        UUID membershipId,
        UUID userId,
        UUID actorId,
        boolean removed
) {}
