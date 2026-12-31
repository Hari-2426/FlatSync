package com.flatsync.task.constants;

import java.util.List;

public final class TaskConstants {

    private TaskConstants() {}

    public static final String DEFAULT_TIMEZONE = "Asia/Kolkata";
    public static final String REF_TASK = "TASK";
    public static final String REF_TASK_SWAP = "TASK_SWAP";
    public static final String REF_TASK_SCHEDULE = "TASK_SCHEDULE";
    public static final String DEST_TASK_UPDATES = "/queue/task-updates";
    public static final int DEFAULT_ROLLING_WINDOW_DAYS = 7;
    public static final int SWAP_EXPIRY_HOURS = 48;

    public static final List<String> QUICK_SUGGESTIONS = List.of(
            "Clean the kitchen",
            "Take out garbage",
            "Buy groceries",
            "Clean bathroom",
            "Refill drinking water",
            "Wash dishes",
            "Sweep living room",
            "Pay electricity bill"
    );
}
