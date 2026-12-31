package com.flatsync.messaging.exception;

import com.flatsync.exception.ResourceNotFoundException;

public class ConversationNotFoundException extends ResourceNotFoundException {
    public ConversationNotFoundException(String message) {
        super("CONVERSATION_NOT_FOUND", message);
    }
}
