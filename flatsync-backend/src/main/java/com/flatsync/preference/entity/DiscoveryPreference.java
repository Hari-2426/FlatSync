package com.flatsync.preference.entity;

import com.flatsync.common.entity.BaseEntity;
import com.flatsync.preference.enums.FurnishingPreference;
import com.flatsync.preference.enums.RoomSharingPreference;
import com.flatsync.user.entity.User;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
        name = "discovery_preferences",
        uniqueConstraints = @UniqueConstraint(name = "uq_discovery_preferences_user_id", columnNames = "user_id")
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DiscoveryPreference extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, foreignKey = @ForeignKey(name = "fk_discovery_preferences_user"))
    private User user;

    @Column(name = "preferred_city", length = 100)
    private String preferredCity;

    @Column(name = "minimum_budget", precision = 12, scale = 2)
    private BigDecimal minimumBudget;

    @Column(name = "maximum_budget", precision = 12, scale = 2)
    private BigDecimal maximumBudget;

    @Column(name = "move_in_date")
    private LocalDate moveInDate;

    @Column(name = "flexible_move_in", nullable = false)
    @Builder.Default
    private boolean flexibleMoveIn = false;

    @Enumerated(EnumType.STRING)
    @Column(name = "room_sharing_preference", length = 30)
    private RoomSharingPreference roomSharingPreference;

    @Enumerated(EnumType.STRING)
    @Column(name = "furnishing_preference", length = 30)
    private FurnishingPreference furnishingPreference;

    @OneToMany(mappedBy = "discoveryPreference", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<PreferredLocality> preferredLocalities = new ArrayList<>();
}
