package com.flatsync.taskrotation.exception;

import com.flatsync.exception.ResourceNotFoundException;

public class TaskScheduleNotFoundException extends ResourceNotFoundException {
    public TaskScheduleNotFoundException(String message) {
        super("TASK_SCHEDULE_NOT_FOUND", message);
    }
}
