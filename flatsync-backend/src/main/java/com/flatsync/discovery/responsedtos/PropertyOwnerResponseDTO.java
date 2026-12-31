package com.flatsync.discovery.responsedtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * Strictly public-facing owner summary for Property Details.
 * NEVER exposes email address, mobile number, password hash, home address,
 * storage keys, or private profile fields.
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PropertyOwnerResponseDTO {
    private String displayName;
    private String initials;
    private boolean emailVerified;
    private Instant memberSince;
    private String occupation;
}
