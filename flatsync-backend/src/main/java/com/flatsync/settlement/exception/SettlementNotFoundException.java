package com.flatsync.settlement.exception;

import com.flatsync.exception.ResourceNotFoundException;

public class SettlementNotFoundException extends ResourceNotFoundException {
    public SettlementNotFoundException(String message) {
        super("SETTLEMENT_NOT_FOUND", message);
    }
}
