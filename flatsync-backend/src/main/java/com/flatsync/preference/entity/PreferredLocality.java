package com.flatsync.preference.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(
        name = "preferred_localities",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_preferred_localities_pair",
                columnNames = {"discovery_preference_id", "locality_name"}
        )
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PreferredLocality {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "discovery_preference_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_preferred_localities_discovery")
    )
    private DiscoveryPreference discoveryPreference;

    @Column(name = "locality_name", nullable = false, length = 100)
    private String localityName;
}
