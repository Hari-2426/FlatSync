package com.flatsync.profile.entity;

import com.flatsync.common.entity.BaseEntity;
import com.flatsync.profile.enums.Gender;
import com.flatsync.profile.enums.Occupation;
import com.flatsync.profile.enums.OnboardingStep;
import com.flatsync.user.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(
        name = "user_profiles",
        uniqueConstraints = @UniqueConstraint(name = "uq_user_profiles_user_id", columnNames = "user_id")
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserProfile extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, foreignKey = @ForeignKey(name = "fk_user_profiles_user"))
    private User user;

    @Column(name = "profile_image_key", length = 255)
    private String profileImageKey;

    @Column(name = "mobile_number", length = 20)
    private String mobileNumber;

    @Column(name = "date_of_birth")
    private LocalDate dateOfBirth;

    @Enumerated(EnumType.STRING)
    @Column(name = "gender", length = 30)
    private Gender gender;

    @Enumerated(EnumType.STRING)
    @Column(name = "occupation", length = 40)
    private Occupation occupation;

    @Column(name = "current_city", length = 100)
    private String currentCity;

    @Column(name = "address_line_1", length = 150)
    private String addressLine1;

    @Column(name = "address_line_2", length = 150)
    private String addressLine2;

    @Column(name = "state", length = 100)
    private String state;

    @Column(name = "pin_code", length = 10)
    private String pinCode;

    @Column(name = "country", length = 100)
    private String country;

    @Column(name = "bio", length = 300)
    private String bio;

    @Column(name = "onboarding_completed", nullable = false)
    @Builder.Default
    private boolean onboardingCompleted = false;

    @Enumerated(EnumType.STRING)
    @Column(name = "onboarding_step", nullable = false, length = 40)
    @Builder.Default
    private OnboardingStep onboardingStep = OnboardingStep.PERSONAL_INFO;

    @Column(name = "onboarding_completed_at")
    private Instant onboardingCompletedAt;
}
