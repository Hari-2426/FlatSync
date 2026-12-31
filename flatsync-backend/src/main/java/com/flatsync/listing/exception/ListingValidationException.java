package com.flatsync.listing.exception;

import lombok.Getter;

import java.util.Map;

@Getter
public class ListingValidationException extends RuntimeException {

    private final String code;
    private final Map<String, String> fieldErrors;

    public ListingValidationException(String code, String message, Map<String, String> fieldErrors) {
        super(message);
        this.code = code;
        this.fieldErrors = fieldErrors;
    }
}
