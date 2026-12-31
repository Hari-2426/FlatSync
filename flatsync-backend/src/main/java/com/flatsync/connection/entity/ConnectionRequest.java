package com.flatsync.connection.entity;

import com.flatsync.connection.enums.ConnectionStatus;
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
@Table(name = "connection_requests")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConnectionRequest {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sender_id", nullable = false, foreignKey = @ForeignKey(name = "fk_conn_sender"))
    private User sender;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "receiver_id", nullable = false, foreignKey = @ForeignKey(name = "fk_conn_receiver"))
    private User receiver;

    @Column(name = "user_low_id", nullable = false)
    private UUID userLowId;

    @Column(name = "user_high_id", nullable = false)
    private UUID userHighId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ConnectionStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "responded_at")
    private Instant respondedAt;

    @Version
    @Column(name = "version", nullable = false)
    @Builder.Default
    private Long version = 0L;

    @PrePersist
    void prePersist() {
        Instant now = Instant.now();
        if (id == null) id = UUID.randomUUID();
        if (createdAt == null) createdAt = now;
        if (updatedAt == null) updatedAt = now;
        assignCanonicalPair();
    }

    @PreUpdate
    void preUpdate() {
        updatedAt = Instant.now();
    }

    public void assignCanonicalPair() {
        if (sender != null && receiver != null && sender.getId() != null && receiver.getId() != null) {
            UUID[] pair = canonicalPair(sender.getId(), receiver.getId());
            this.userLowId = pair[0];
            this.userHighId = pair[1];
        }
    }

    public static UUID[] canonicalPair(UUID a, UUID b) {
        // Unsigned lexicographical hex order matches PostgreSQL's UUID < UUID operator
        // (Java's UUID.compareTo uses signed 64-bit longs, which orders 0x8..0xf before 0x0..0x7!).
        return a.toString().compareTo(b.toString()) < 0 ? new UUID[]{a, b} : new UUID[]{b, a};
    }
}
