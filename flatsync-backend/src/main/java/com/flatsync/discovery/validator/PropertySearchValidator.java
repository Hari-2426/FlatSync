package com.flatsync.discovery.validator;

import com.flatsync.discovery.constants.DiscoveryConstants;
import com.flatsync.discovery.requestdtos.PropertyFilterRequestDTO;
import com.flatsync.exception.BadRequestException;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
public class PropertySearchValidator {

    public void validateAndNormalize(PropertyFilterRequestDTO filter) {
        if (filter == null) return;

        if (filter.getPage() == null || filter.getPage() < 0) {
            filter.setPage(0);
        }
        if (filter.getSize() == null || filter.getSize() < 1) {
            filter.setSize(DiscoveryConstants.DEFAULT_PAGE_SIZE);
        } else if (filter.getSize() > DiscoveryConstants.MAX_PAGE_SIZE) {
            filter.setSize(DiscoveryConstants.MAX_PAGE_SIZE);
        }

        if (filter.getSearch() != null) {
            String trimmed = filter.getSearch().trim();
            filter.setSearch(trimmed.isEmpty() ? null : trimmed);
        }

        if (filter.getCity() != null) {
            filter.setCity(DiscoveryConstants.normalizeCity(filter.getCity()));
        }

        if (filter.getLocalities() != null) {
            List<String> cleaned = filter.getLocalities().stream()
                    .filter(s -> s != null && !s.isBlank())
                    .map(String::trim)
                    .distinct()
                    .toList();
            filter.setLocalities(cleaned.isEmpty() ? null : cleaned);
        }

        if (filter.getAmenities() != null) {
            List<String> cleaned = filter.getAmenities().stream()
                    .filter(s -> s != null && !s.isBlank())
                    .map(s -> s.trim().toUpperCase())
                    .distinct()
                    .toList();
            filter.setAmenities(cleaned.isEmpty() ? null : cleaned);
        }

        if (filter.getMinimumRent() != null && filter.getMinimumRent().compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException("INVALID_BUDGET", "Minimum rent cannot be negative.");
        }
        if (filter.getMaximumRent() != null && filter.getMaximumRent().compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException("INVALID_BUDGET", "Maximum rent cannot be negative.");
        }
        if (filter.getMinimumRent() != null && filter.getMaximumRent() != null
                && filter.getMinimumRent().compareTo(filter.getMaximumRent()) > 0) {
            throw new BadRequestException("INVALID_BUDGET", "Minimum rent cannot exceed maximum rent.");
        }
        if (filter.getMaximumDeposit() != null && filter.getMaximumDeposit().compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException("INVALID_DEPOSIT", "Maximum deposit cannot be negative.");
        }
    }
}
