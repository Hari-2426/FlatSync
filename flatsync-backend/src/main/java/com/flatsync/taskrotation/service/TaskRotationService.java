package com.flatsync.taskrotation.service;

import com.flatsync.task.entity.HouseholdTask;
import com.flatsync.taskrotation.entity.TaskSchedule;

import java.time.Instant;
import java.util.UUID;

public interface TaskRotationService {
    int generateDueOccurrences(Instant windowEnd);
    int generateForSchedule(UUID scheduleId, Instant windowEnd);
    void scheduleRemindersForAssignment(HouseholdTask task, UUID membershipId);
    void cancelRemindersForTask(UUID taskId);
    int dispatchDueReminders(Instant now);
    void handleMemberDeparted(UUID householdId, UUID membershipId, UUID userId, UUID actorId);
    void handleHouseholdArchived(UUID householdId);
    String peekNextAssigneeName(TaskSchedule schedule);
}
