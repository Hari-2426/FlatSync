package com.flatsync.preference;

import com.flatsync.exception.BadRequestException;
import com.flatsync.preference.requestdtos.DiscoveryPreferenceRequestDTO;
import com.flatsync.preference.validator.PreferenceValidator;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PreferenceValidatorTest {

    private final PreferenceValidator validator = new PreferenceValidator();

    @Test
    void rejectsMinBudgetGreaterThanMaxBudget() {
        DiscoveryPreferenceRequestDTO req = DiscoveryPreferenceRequestDTO.builder()
                .minimumBudget(new BigDecimal("20000"))
                .maximumBudget(new BigDecimal("12000"))
                .build();

        assertThatThrownBy(() -> validator.validateDiscoveryRequest(req, null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Minimum budget cannot exceed maximum budget");
    }

    @Test
    void rejectsPastMoveInDateWhenNewlySelected() {
        DiscoveryPreferenceRequestDTO req = DiscoveryPreferenceRequestDTO.builder()
                .moveInDate(LocalDate.now().minusDays(2))
                .flexibleMoveIn(false)
                .build();

        assertThatThrownBy(() -> validator.validateDiscoveryRequest(req, null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("past");
    }

    @Test
    void deduplicatesLocalitiesCaseInsensitively() {
        List<String> result = validator.deduplicateLocalities(
                List.of("Madhapur", "  madhapur  ", "Gachibowli", "GACHIBOWLI", "")
        );
        assertThat(result).containsExactly("Madhapur", "Gachibowli");
    }
}
