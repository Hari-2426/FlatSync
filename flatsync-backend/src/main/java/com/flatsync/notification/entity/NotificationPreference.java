package com.flatsync.notification.entity;

import com.flatsync.user.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "notification_preferences")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationPreference {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true, foreignKey = @ForeignKey(name = "fk_notification_prefs_user"))
    private User user;

    @Column(name = "message_notifications", nullable = false)
    @Builder.Default
    private boolean messageNotifications = true;

    @Column(name = "connection_notifications", nullable = false)
    @Builder.Default
    private boolean connectionNotifications = true;

    @Column(name = "property_notifications", nullable = false)
    @Builder.Default
    private boolean propertyNotifications = true;

    @Column(name = "enquiry_notifications", nullable = false)
    @Builder.Default
    private boolean enquiryNotifications = true;

    @Column(name = "household_notifications", nullable = false)
    @Builder.Default
    private boolean householdNotifications = true;

    @Column(name = "task_notifications", nullable = false)
    @Builder.Default
    private boolean taskNotifications = true;

    @Column(name = "expense_notifications", nullable = false)
    @Builder.Default
    private boolean expenseNotifications = true;

    @Column(name = "system_notifications", nullable = false)
    @Builder.Default
    private boolean systemNotifications = true;

    @Column(name = "sound_enabled", nullable = false)
    @Builder.Default
    private boolean soundEnabled = false;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        if (this.id == null) {
            this.id = UUID.randomUUID();
        }
        Instant now = Instant.now();
        if (this.createdAt == null) {
            this.createdAt = now;
        }
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }
}
