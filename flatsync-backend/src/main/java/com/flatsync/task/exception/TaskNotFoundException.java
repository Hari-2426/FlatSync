package com.flatsync.task.exception;

import com.flatsync.exception.ResourceNotFoundException;

public class TaskNotFoundException extends ResourceNotFoundException {
    public TaskNotFoundException(String message) {
        super("TASK_NOT_FOUND", message);
    }
}
