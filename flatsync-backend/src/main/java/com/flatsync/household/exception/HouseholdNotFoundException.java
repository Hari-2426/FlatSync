package com.flatsync.household.exception;

import com.flatsync.exception.ResourceNotFoundException;

public class HouseholdNotFoundException extends ResourceNotFoundException {

    public HouseholdNotFoundException(String message) {
        super("HOUSEHOLD_NOT_FOUND", message);
    }
}
