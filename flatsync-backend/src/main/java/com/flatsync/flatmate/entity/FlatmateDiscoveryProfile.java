package com.flatsync.flatmate.entity;

import com.flatsync.common.entity.BaseEntity;
import com.flatsync.flatmate.enums.DiscoveryVisibility;
import com.flatsync.flatmate.enums.FlatmateIntent;
import com.flatsync.listing.entity.FlatListing;
import com.flatsync.preference.enums.RoomSharingPreference;
import com.flatsync.user.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(
        name = "flatmate_discovery_profiles",
        uniqueConstraints = @UniqueConstraint(name = "uq_fdp_user_id", columnNames = "user_id")
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FlatmateDiscoveryProfile extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, foreignKey = @ForeignKey(name = "fk_fdp_user"))
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(name = "intent", nullable = false, length = 24)
    private FlatmateIntent intent;

    @Enumerated(EnumType.STRING)
    @Column(name = "visibility", nullable = false, length = 16)
    @Builder.Default
    private DiscoveryVisibility visibility = DiscoveryVisibility.HIDDEN;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "linked_listing_id", foreignKey = @ForeignKey(name = "fk_fdp_listing"))
    private FlatListing linkedListing;

    @Column(name = "bio_override", length = 300)
    private String overrideBio;

    @Column(name = "preferred_city", length = 100)
    private String overrideCity;

    @Column(name = "preferred_localities", columnDefinition = "TEXT")
    private String overrideLocalities;

    @Column(name = "minimum_budget", precision = 12, scale = 2)
    private BigDecimal overrideMinBudget;

    @Column(name = "maximum_budget", precision = 12, scale = 2)
    private BigDecimal overrideMaxBudget;

    @Column(name = "move_in_date")
    private LocalDate overrideMoveInDate;

    @Column(name = "flexible_move_in", nullable = false)
    @Builder.Default
    private Boolean overrideFlexibleMove = false;

    @Enumerated(EnumType.STRING)
    @Column(name = "room_sharing_preference", length = 30)
    private RoomSharingPreference overrideRoomPref;

    @Column(name = "share_food", nullable = false)
    @Builder.Default
    private boolean showFoodPreference = true;

    @Column(name = "share_smoking", nullable = false)
    @Builder.Default
    private boolean showSmoking = true;

    @Column(name = "share_drinking", nullable = false)
    @Builder.Default
    private boolean showDrinking = true;

    @Column(name = "share_cleanliness", nullable = false)
    @Builder.Default
    private boolean showCleanliness = true;

    @Column(name = "share_sleep_schedule", nullable = false)
    @Builder.Default
    private boolean showSleepSchedule = true;

    @Column(name = "share_pets", nullable = false)
    @Builder.Default
    private boolean showPetPreference = true;

    @Column(name = "share_guest_frequency", nullable = false)
    @Builder.Default
    private boolean showGuestFrequency = true;

    @Column(name = "share_work_mode", nullable = false)
    @Builder.Default
    private boolean showWorkingMode = true;

    @Column(name = "share_move_in", nullable = false)
    @Builder.Default
    private boolean shareMoveIn = true;

    @Column(name = "share_personality", nullable = false)
    @Builder.Default
    private boolean showPersonality = true;

    @Column(name = "visibility_updated_at")
    private Instant visibilityUpdatedAt;

    @Version
    @Column(name = "version", nullable = false)
    @Builder.Default
    private Long version = 0L;
}
