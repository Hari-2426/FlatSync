package com.flatsync.listing.exception;

import com.flatsync.authentication.exception.ConflictException;

public class ListingVersionConflictException extends ConflictException {
    public ListingVersionConflictException(String message) {
        super("LISTING_VERSION_CONFLICT", message);
    }
}
