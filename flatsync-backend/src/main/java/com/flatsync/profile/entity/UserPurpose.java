package com.flatsync.profile.entity;

import com.flatsync.profile.enums.UserPurposeType;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "user_purposes")
@Getter
@Setter
@NoArgsConstructor
public class UserPurpose {

    @EmbeddedId
    private UserPurposeId id;

    public UserPurpose(UUID userId, UserPurposeType purpose) {
        this.id = new UserPurposeId(userId, purpose);
    }

    public UserPurposeType getPurpose() {
        return id != null ? id.getPurpose() : null;
    }
}
