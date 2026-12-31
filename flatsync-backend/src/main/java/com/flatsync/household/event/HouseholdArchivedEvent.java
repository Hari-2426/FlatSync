package com.flatsync.household.event;

import java.util.UUID;

public record HouseholdArchivedEvent(
        UUID householdId,
        UUID actorId
) {}
