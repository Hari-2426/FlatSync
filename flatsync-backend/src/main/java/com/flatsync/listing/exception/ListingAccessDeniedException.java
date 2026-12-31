package com.flatsync.listing.exception;

import com.flatsync.exception.ForbiddenException;

public class ListingAccessDeniedException extends ForbiddenException {
    public ListingAccessDeniedException(String message) {
        super("LISTING_ACCESS_DENIED", message);
    }
}
