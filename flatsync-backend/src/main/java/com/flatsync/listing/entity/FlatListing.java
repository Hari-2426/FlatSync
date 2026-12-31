package com.flatsync.listing.entity;

import com.flatsync.common.entity.BaseEntity;
import com.flatsync.listing.enums.ListingStatus;
import com.flatsync.user.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "flat_listings")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FlatListing extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false, foreignKey = @ForeignKey(name = "fk_flat_listings_owner"))
    private User owner;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private ListingStatus status = ListingStatus.DRAFT;

    @Column(name = "published_revision_id")
    private UUID publishedRevisionId;

    @Column(name = "draft_revision_id")
    private UUID draftRevisionId;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Column(name = "paused_at")
    private Instant pausedAt;

    @Column(name = "occupied_at")
    private Instant occupiedAt;

    @Column(name = "expires_at")
    private Instant expiresAt;

    @Column(name = "removed_at")
    private Instant removedAt;

    @Column(name = "moderation_status", nullable = false, length = 24)
    @Builder.Default
    private String moderationStatus = "CLEAR";

    @Column(name = "moderation_reason", length = 500)
    private String moderationReason;

    @Column(name = "moderated_at")
    private Instant moderatedAt;

    @Column(name = "moderated_by")
    private UUID moderatedBy;

    @Version
    @Column(name = "version", nullable = false)
    @Builder.Default
    private Long version = 0L;
}
