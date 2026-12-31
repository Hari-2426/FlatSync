package com.flatsync.listing.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "flat_listing_preferences")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ListingPreference {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "revision_id", nullable = false, unique = true)
    private FlatListingRevision revision;

    @Column(name = "occupation_preference", length = 30)
    private String occupationPreference;

    @Column(name = "food_preference", length = 30)
    private String foodPreference;

    @Column(name = "smoking_policy", length = 30)
    private String smokingPolicy;

    @Column(name = "drinking_policy", length = 30)
    private String drinkingPolicy;

    @Column(name = "pet_policy", length = 30)
    private String petPolicy;

    @Column(name = "guest_policy", length = 30)
    private String guestPolicy;

    @Column(name = "cleanliness_preference", length = 30)
    private String cleanlinessPreference;

    @Column(name = "sleep_schedule", length = 30)
    private String sleepSchedule;

    @Column(name = "house_rules", length = 1000)
    private String houseRules;
}
