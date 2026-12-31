package com.flatsync.location.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Arrays;
import java.util.UUID;

@Entity
@Table(name = "cities")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class City {

    @Id
    private UUID id;

    @Column(name = "canonical_name", nullable = false, length = 100)
    private String canonicalName;

    @Column(name = "state_name", nullable = false, length = 100)
    private String stateName;

    @Column(name = "is_union_territory", nullable = false)
    private boolean unionTerritory;

    @Column(name = "aliases", length = 255)
    private String aliases;

    @Column(name = "popular", nullable = false)
    private boolean popular;

    @Column(name = "display_order", nullable = false)
    private int displayOrder;

    public boolean matchesAliasOrName(String queryLower) {
        if (queryLower == null || queryLower.isBlank()) return false;
        if (canonicalName.equalsIgnoreCase(queryLower)) return true;
        if (aliases == null || aliases.isBlank()) return false;
        return Arrays.stream(aliases.split("\\|"))
                .map(String::trim)
                .anyMatch(a -> a.equalsIgnoreCase(queryLower));
    }
}
