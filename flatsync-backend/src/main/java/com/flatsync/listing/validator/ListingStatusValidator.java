package com.flatsync.listing.validator;

import com.flatsync.listing.enums.ListingStatus;
import com.flatsync.listing.exception.InvalidListingStatusException;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

@Component
public class ListingStatusValidator {

    private static final Map<ListingStatus, Set<ListingStatus>> ALLOWED_TRANSITIONS =
            new EnumMap<>(ListingStatus.class);

    static {
        ALLOWED_TRANSITIONS.put(ListingStatus.DRAFT, EnumSet.of(ListingStatus.ACTIVE, ListingStatus.REMOVED));
        ALLOWED_TRANSITIONS.put(ListingStatus.ACTIVE, EnumSet.of(
                ListingStatus.PAUSED, ListingStatus.OCCUPIED, ListingStatus.EXPIRED, ListingStatus.REMOVED));
        ALLOWED_TRANSITIONS.put(ListingStatus.PAUSED, EnumSet.of(
                ListingStatus.ACTIVE, ListingStatus.OCCUPIED, ListingStatus.REMOVED));
        ALLOWED_TRANSITIONS.put(ListingStatus.OCCUPIED, EnumSet.of(ListingStatus.ACTIVE, ListingStatus.REMOVED));
        ALLOWED_TRANSITIONS.put(ListingStatus.EXPIRED, EnumSet.of(ListingStatus.ACTIVE, ListingStatus.REMOVED));
        ALLOWED_TRANSITIONS.put(ListingStatus.REMOVED, EnumSet.noneOf(ListingStatus.class));
    }

    public void validateTransition(ListingStatus from, ListingStatus to) {
        if (from == to) {
            return;
        }
        Set<ListingStatus> allowed = ALLOWED_TRANSITIONS.getOrDefault(from, EnumSet.noneOf(ListingStatus.class));
        if (!allowed.contains(to)) {
            throw new InvalidListingStatusException(
                    "Cannot transition listing from " + from + " to " + to + "."
            );
        }
    }
}
