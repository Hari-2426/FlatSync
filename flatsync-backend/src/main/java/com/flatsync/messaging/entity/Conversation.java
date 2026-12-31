package com.flatsync.messaging.entity;

import com.flatsync.listing.entity.FlatListing;
import com.flatsync.messaging.enums.ConversationType;
import com.flatsync.messaging.enums.EnquiryStatus;
import com.flatsync.user.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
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
@Table(name = "conversations")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Conversation {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(name = "conversation_type", nullable = false, length = 24)
    private ConversationType conversationType;

    @Column(name = "user_low_id", nullable = false)
    private UUID userLowId;

    @Column(name = "user_high_id", nullable = false)
    private UUID userHighId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "listing_id", foreignKey = @ForeignKey(name = "fk_conv_listing"))
    private FlatListing listing;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "enquiry_initiator_id", foreignKey = @ForeignKey(name = "fk_conv_enquiry_initiator"))
    private User enquiryInitiator;

    @Enumerated(EnumType.STRING)
    @Column(name = "enquiry_status", length = 20)
    private EnquiryStatus enquiryStatus;

    @Column(name = "last_message_id")
    private UUID lastMessageId;

    @Column(name = "last_message_at")
    private Instant lastMessageAt;

    @Column(name = "next_message_sequence", nullable = false)
    @Builder.Default
    private Long nextMessageSequence = 1L;

    @Version
    @Column(name = "version", nullable = false)
    @Builder.Default
    private Long version = 0L;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void prePersist() {
        Instant now = Instant.now();
        if (id == null) id = UUID.randomUUID();
        if (nextMessageSequence == null || nextMessageSequence < 1L) nextMessageSequence = 1L;
        if (createdAt == null) createdAt = now;
        if (updatedAt == null) updatedAt = now;
    }

    @PreUpdate
    void preUpdate() {
        updatedAt = Instant.now();
    }

    public static UUID[] canonicalPair(UUID a, UUID b) {
        // Unsigned lexicographical hex order matches PostgreSQL's UUID < UUID operator.
        return a.toString().compareTo(b.toString()) < 0 ? new UUID[]{a, b} : new UUID[]{b, a};
    }

    public UUID getOtherUserId(UUID myUserId) {
        return userLowId.equals(myUserId) ? userHighId : userLowId;
    }

    public boolean includesUser(UUID userId) {
        return userLowId.equals(userId) || userHighId.equals(userId);
    }

    public long allocateNextSequence() {
        long current = this.nextMessageSequence != null ? this.nextMessageSequence : 1L;
        this.nextMessageSequence = current + 1L;
        return current;
    }
}
