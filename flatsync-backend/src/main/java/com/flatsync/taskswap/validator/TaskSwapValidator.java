package com.flatsync.taskswap.validator;

import com.flatsync.exception.BadRequestException;
import com.flatsync.task.entity.HouseholdTask;
import com.flatsync.task.enums.TaskStatus;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class TaskSwapValidator {

    public void validateTaskEligible(HouseholdTask task, String label) {
        if (task.getStatus() == TaskStatus.COMPLETED || task.getStatus() == TaskStatus.CANCELLED) {
            throw new BadRequestException("TASK_NOT_SWAPPABLE",
                    label + " cannot be swapped because it is " + task.getStatus().name().toLowerCase() + ".");
        }
    }

    public void validateDifferentTasksAndUsers(UUID offeredId, UUID requestedId, UUID requesterId, UUID recipientId) {
        if (offeredId.equals(requestedId)) {
            throw new BadRequestException("SAME_TASK_SWAP", "Choose two different tasks to swap.");
        }
        if (requesterId.equals(recipientId)) {
            throw new BadRequestException("SELF_SWAP_NOT_ALLOWED", "You cannot swap tasks with yourself.");
        }
    }
}
