package com.flatsync.notification.constants;

public final class NotificationConstants {

    private NotificationConstants() {
    }

    public static final int DEFAULT_PAGE_SIZE = 20;
    public static final int MAX_PAGE_SIZE = 50;
    public static final int MAX_TITLE_LENGTH = 160;
    public static final int MAX_MESSAGE_LENGTH = 500;

    public static final String DEST_NOTIFICATION_UPDATES = "/queue/notification-updates";

    // Reference types (allowlisted for safe client-side navigation)
    public static final String REF_CONVERSATION = "CONVERSATION";
    public static final String REF_CONNECTION_REQUEST = "CONNECTION_REQUEST";
    public static final String REF_CONNECTION = "CONNECTION";
    public static final String REF_LISTING = "LISTING";
    public static final String REF_SECURITY = "SECURITY";
    public static final String REF_SYSTEM = "SYSTEM";

    // WebSocket event types
    public static final String WS_CREATED = "NOTIFICATION_CREATED";
    public static final String WS_UPDATED = "NOTIFICATION_UPDATED";
    public static final String WS_READ = "NOTIFICATION_READ";
    public static final String WS_ALL_READ = "ALL_NOTIFICATIONS_READ";
    public static final String WS_DELETED = "NOTIFICATION_DELETED";
    public static final String WS_UNREAD_COUNT = "UNREAD_COUNT_UPDATED";
}
