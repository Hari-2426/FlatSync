package com.flatsync.messaging.exception;

import com.flatsync.exception.BadRequestException;

public class InvalidMessageException extends BadRequestException {
    public InvalidMessageException(String code, String message) {
        super(code, message);
    }
}
