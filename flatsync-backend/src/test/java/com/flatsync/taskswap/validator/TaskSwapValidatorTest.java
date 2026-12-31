package com.flatsync.taskswap.validator;

import com.flatsync.exception.BadRequestException;
import com.flatsync.task.entity.HouseholdTask;
import com.flatsync.task.enums.TaskStatus;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TaskSwapValidatorTest {

    private final TaskSwapValidator validator = new TaskSwapValidator();

    @Test
    void rejectsCompletedCancelledSelfAndSameTaskSwaps() {
        HouseholdTask completed = HouseholdTask.builder().status(TaskStatus.COMPLETED).build();
        HouseholdTask cancelled = HouseholdTask.builder().status(TaskStatus.CANCELLED).build();
        HouseholdTask pending = HouseholdTask.builder().status(TaskStatus.PENDING).build();

        assertThrows(BadRequestException.class, () -> validator.validateTaskEligible(completed, "Task"));
        assertThrows(BadRequestException.class, () -> validator.validateTaskEligible(cancelled, "Task"));
        assertDoesNotThrow(() -> validator.validateTaskEligible(pending, "Task"));

        UUID same = UUID.randomUUID();
        assertThrows(BadRequestException.class, () -> validator.validateDifferentTasksAndUsers(same, same, UUID.randomUUID(), UUID.randomUUID()));
        assertThrows(BadRequestException.class, () -> validator.validateDifferentTasksAndUsers(UUID.randomUUID(), UUID.randomUUID(), same, same));
        assertDoesNotThrow(() -> validator.validateDifferentTasksAndUsers(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID()));
    }
}
