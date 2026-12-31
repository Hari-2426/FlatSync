package com.flatsync.taskrotation.validator;

import com.flatsync.exception.BadRequestException;
import com.flatsync.taskrotation.enums.AssignmentMode;
import com.flatsync.taskrotation.enums.RecurrenceType;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Component
public class TaskScheduleValidator {

    public void validateScheduleConfig(
            RecurrenceType recurrenceType,
            Integer interval,
            LocalDate startDate,
            LocalDate endDate,
            AssignmentMode mode,
            List<UUID> rotationMembers
    ) {
        if (recurrenceType == null) {
            throw new BadRequestException("RECURRENCE_REQUIRED", "A recurring frequency is required.");
        }
        if (interval != null && (interval < 1 || interval > 365)) {
            throw new BadRequestException("INVALID_INTERVAL", "Recurrence interval must be between 1 and 365.");
        }
        if (startDate != null && endDate != null && endDate.isBefore(startDate)) {
            throw new BadRequestException("INVALID_DATE_RANGE", "End date cannot be earlier than start date.");
        }
        if (mode == AssignmentMode.ROUND_ROBIN && (rotationMembers == null || rotationMembers.isEmpty())) {
            throw new BadRequestException("ROTATION_MEMBERS_REQUIRED",
                    "Select at least one member for automatic rotation.");
        }
    }
}
