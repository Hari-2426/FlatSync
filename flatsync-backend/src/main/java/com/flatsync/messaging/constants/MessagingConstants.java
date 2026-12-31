package com.flatsync.messaging.constants;

public final class MessagingConstants {

    private MessagingConstants() {
    }

    public static final int MAX_MESSAGE_LENGTH = 4000;
    public static final int DEFAULT_HISTORY_LIMIT = 30;
    public static final int MAX_HISTORY_LIMIT = 100;
    public static final int DEFAULT_CONVERSATION_LIMIT = 40;

    public static final int MAX_MESSAGES_PER_MINUTE = 60;
    public static final long PRESENCE_OFFLINE_GRACE_MS = 6000L;
    public static final long TYPING_EXPIRY_MS = 5000L;

    public static final String WS_ENDPOINT = "/ws";
    public static final String APP_PREFIX = "/app";
    public static final String USER_PREFIX = "/user";
    public static final String QUEUE_PREFIX = "/queue";

    public static final String DEST_MESSAGES = "/queue/messages";
    public static final String DEST_MESSAGE_ACK = "/queue/message-ack";
    public static final String DEST_RECEIPTS = "/queue/receipts";
    public static final String DEST_TYPING = "/queue/typing";
    public static final String DEST_PRESENCE = "/queue/presence";
    public static final String DEST_CONVERSATIONS = "/queue/conversations";
    public static final String DEST_NOTIFICATIONS = "/queue/notifications";
    public static final String DEST_ERRORS = "/queue/errors";
}
