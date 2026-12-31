package com.flatsync.listing.exception;

import com.flatsync.exception.ResourceNotFoundException;

public class ListingNotFoundException extends ResourceNotFoundException {
    public ListingNotFoundException(String message) {
        super("LISTING_NOT_FOUND", message);
    }
}
