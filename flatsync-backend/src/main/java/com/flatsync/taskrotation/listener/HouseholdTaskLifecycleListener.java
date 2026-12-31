package com.flatsync.taskrotation.listener;

import com.flatsync.household.event.HouseholdArchivedEvent;
import com.flatsync.household.event.HouseholdMemberDepartedEvent;
import com.flatsync.taskrotation.service.TaskRotationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class HouseholdTaskLifecycleListener {

    private final TaskRotationService rotationService;

    @EventListener
    public void onMemberDeparted(HouseholdMemberDepartedEvent event) {
        try {
            rotationService.handleMemberDeparted(
                    event.householdId(), event.membershipId(), event.userId(), event.actorId());
        } catch (Exception ex) {
            log.warn("Failed to reconcile tasks on member departure householdId={} userId={}",
                    event.householdId(), event.userId(), ex);
        }
    }

    @EventListener
    public void onHouseholdArchived(HouseholdArchivedEvent event) {
        try {
            rotationService.handleHouseholdArchived(event.householdId());
        } catch (Exception ex) {
            log.warn("Failed to close task schedules on household archive householdId={}",
                    event.householdId(), ex);
        }
    }
}
