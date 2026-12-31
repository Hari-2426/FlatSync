package com.flatsync.taskswap.exception;

import com.flatsync.exception.ResourceNotFoundException;

public class TaskSwapNotFoundException extends ResourceNotFoundException {
    public TaskSwapNotFoundException(String message) {
        super("TASK_SWAP_NOT_FOUND", message);
    }
}
