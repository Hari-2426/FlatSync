package com.flatsync.location.entity;

import com.flatsync.location.enums.LocationMode;
import com.flatsync.user.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

/**
 * Per-user committed search location & recent location history.
 * Strictly separate from user_profiles.current_city and discovery_preferences.
 * Precise GPS coordinates are NEVER persisted.
 */
@Entity
@Table(name = "user_search_locations")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserSearchLocation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, foreignKey = @ForeignKey(name = "fk_user_search_loc_user"))
    private User user;

    @Column(name = "city_name", length = 100)
    private String cityName;

    @Column(name = "state_name", length = 100)
    private String stateName;

    @Column(name = "locality_name", length = 120)
    private String localityName;

    @Enumerated(EnumType.STRING)
    @Column(name = "location_mode", nullable = false, length = 20)
    @Builder.Default
    private LocationMode locationMode = LocationMode.CITY;

    @Column(name = "location_source", nullable = false, length = 30)
    @Builder.Default
    private String locationSource = "MANUAL";

    @Column(name = "is_current_selection", nullable = false)
    @Builder.Default
    private boolean currentSelection = false;

    @Column(name = "selected_at", nullable = false)
    private Instant selectedAt;

    @PrePersist
    void prePersist() {
        if (selectedAt == null) {
            selectedAt = Instant.now();
        }
    }
}
