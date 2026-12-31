package com.flatsync.messaging.exception;

import com.flatsync.exception.ForbiddenException;

public class MessagingNotAllowedException extends ForbiddenException {
    public MessagingNotAllowedException(String code, String message) {
        super(code, message);
    }
}
