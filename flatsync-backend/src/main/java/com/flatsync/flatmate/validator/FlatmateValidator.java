package com.flatsync.flatmate.validator;

import com.flatsync.exception.BadRequestException;
import com.flatsync.flatmate.constants.CompatibilityConstants;
import com.flatsync.flatmate.requestdtos.FlatmateFilterRequestDTO;
import com.flatsync.flatmate.requestdtos.UpdateFlatmateProfileRequestDTO;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
public class FlatmateValidator {

    public void validateFilter(FlatmateFilterRequestDTO filter) {
        if (filter == null) return;
        if (filter.getPage() == null || filter.getPage() < 0) {
            filter.setPage(0);
        }
        if (filter.getSize() == null || filter.getSize() < 1) {
            filter.setSize(CompatibilityConstants.DEFAULT_PAGE_SIZE);
        } else if (filter.getSize() > CompatibilityConstants.MAX_PAGE_SIZE) {
            filter.setSize(CompatibilityConstants.MAX_PAGE_SIZE);
        }
        if (filter.getSearch() != null) {
            String trimmed = filter.getSearch().trim();
            filter.setSearch(trimmed.isEmpty() ? null : trimmed);
        }
        if (filter.getLocalities() != null) {
            List<String> clean = filter.getLocalities().stream()
                    .filter(s -> s != null && !s.isBlank())
                    .map(String::trim)
                    .distinct()
                    .toList();
            filter.setLocalities(clean.isEmpty() ? null : clean);
        }
        if (filter.getMinimumBudget() != null && filter.getMinimumBudget().compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException("INVALID_BUDGET", "Minimum budget cannot be negative.");
        }
        if (filter.getMaximumBudget() != null && filter.getMaximumBudget().compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException("INVALID_BUDGET", "Maximum budget cannot be negative.");
        }
        if (filter.getMinimumBudget() != null && filter.getMaximumBudget() != null
                && filter.getMinimumBudget().compareTo(filter.getMaximumBudget()) > 0) {
            throw new BadRequestException("INVALID_BUDGET", "Minimum budget cannot exceed maximum budget.");
        }
    }

    public void validateProfileUpdate(UpdateFlatmateProfileRequestDTO req) {
        if (req.getOverrideMinBudget() != null && req.getOverrideMaxBudget() != null
                && req.getOverrideMinBudget().compareTo(req.getOverrideMaxBudget()) > 0) {
            throw new BadRequestException("INVALID_BUDGET", "Minimum budget cannot exceed maximum budget.");
        }
    }
}
