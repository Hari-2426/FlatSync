package com.flatsync.listing.exception;

import com.flatsync.exception.BadRequestException;

public class InvalidListingStatusException extends BadRequestException {
    public InvalidListingStatusException(String message) {
        super("INVALID_LISTING_STATUS_TRANSITION", message);
    }
}
