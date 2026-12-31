package com.flatsync.taskrotation.validator;

import com.flatsync.exception.BadRequestException;
import com.flatsync.taskrotation.enums.AssignmentMode;
import com.flatsync.taskrotation.enums.RecurrenceType;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TaskScheduleValidatorTest {

    private final TaskScheduleValidator validator = new TaskScheduleValidator();

    @Test
    void validatesRecurrenceIntervalDatesAndParticipants() {
        LocalDate start = LocalDate.of(2027, 1, 1);
        assertThrows(BadRequestException.class, () -> validator.validateScheduleConfig(
                null, 1, start, null, AssignmentMode.FIXED_MEMBER, List.of()));
        assertThrows(BadRequestException.class, () -> validator.validateScheduleConfig(
                RecurrenceType.DAILY, 0, start, null, AssignmentMode.UNASSIGNED, List.of()));
        assertThrows(BadRequestException.class, () -> validator.validateScheduleConfig(
                RecurrenceType.WEEKLY, 1, start, start.minusDays(1), AssignmentMode.UNASSIGNED, List.of()));
        assertThrows(BadRequestException.class, () -> validator.validateScheduleConfig(
                RecurrenceType.WEEKLY, 1, start, null, AssignmentMode.ROUND_ROBIN, List.of()));
        assertDoesNotThrow(() -> validator.validateScheduleConfig(
                RecurrenceType.WEEKLY, 1, start, start.plusDays(30), AssignmentMode.ROUND_ROBIN, List.of(UUID.randomUUID())));
    }
}
