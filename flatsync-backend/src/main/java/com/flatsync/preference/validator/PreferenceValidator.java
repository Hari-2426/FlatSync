package com.flatsync.preference.validator;

import com.flatsync.exception.BadRequestException;
import com.flatsync.preference.requestdtos.DiscoveryPreferenceRequestDTO;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Component
public class PreferenceValidator {

    public void validateDiscoveryRequest(DiscoveryPreferenceRequestDTO request, LocalDate existingMoveInDate) {
        if (request.getMinimumBudget() != null && request.getMinimumBudget().compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException("INVALID_BUDGET", "Minimum budget cannot be negative.");
        }
        if (request.getMaximumBudget() != null && request.getMaximumBudget().compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException("INVALID_BUDGET", "Maximum budget cannot be negative.");
        }
        if (request.getMinimumBudget() != null
                && request.getMaximumBudget() != null
                && request.getMinimumBudget().compareTo(request.getMaximumBudget()) > 0) {
            throw new BadRequestException("INVALID_BUDGET_RANGE",
                    "Minimum budget cannot exceed maximum budget.");
        }
        // Only reject past move-in dates when newly selected or changed
        if (!request.isFlexibleMoveIn() && request.getMoveInDate() != null) {
            boolean unchanged = request.getMoveInDate().equals(existingMoveInDate);
            if (!unchanged && request.getMoveInDate().isBefore(LocalDate.now())) {
                throw new BadRequestException("INVALID_MOVE_IN_DATE",
                        "Move-in date cannot be in the past.");
            }
        }
    }

    public List<String> deduplicateLocalities(List<String> rawLocalities) {
        if (rawLocalities == null || rawLocalities.isEmpty()) {
            return List.of();
        }
        Map<String, String> unique = new LinkedHashMap<>();
        for (String item : rawLocalities) {
            if (item == null) continue;
            String cleaned = item.trim().replaceAll("\\s{2,}", " ");
            if (cleaned.isEmpty()) continue;
            String key = cleaned.toLowerCase(Locale.ROOT);
            unique.putIfAbsent(key, cleaned);
        }
        return new ArrayList<>(unique.values());
    }
}
