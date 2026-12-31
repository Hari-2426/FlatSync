package com.flatsync.admin.analytics.controller;

import com.flatsync.common.responsedtos.ApiResponseDTO;
import com.flatsync.connection.enums.ConnectionStatus;
import com.flatsync.connection.repository.ConnectionRequestRepository;
import com.flatsync.flatmate.enums.DiscoveryVisibility;
import com.flatsync.flatmate.repository.FlatmateDiscoveryProfileRepository;
import com.flatsync.household.entity.Household;
import com.flatsync.household.enums.HouseholdStatus;
import com.flatsync.household.enums.MembershipStatus;
import com.flatsync.household.repository.HouseholdMemberRepository;
import com.flatsync.household.repository.HouseholdRepository;
import com.flatsync.listing.entity.FlatListing;
import com.flatsync.listing.entity.FlatListingRevision;
import com.flatsync.listing.enums.ListingStatus;
import com.flatsync.listing.repository.ListingRepository;
import com.flatsync.listing.repository.ListingRevisionRepository;
import com.flatsync.moderation.entity.UserReport;
import com.flatsync.moderation.enums.ReportStatus;
import com.flatsync.moderation.repository.UserReportRepository;
import com.flatsync.profile.entity.UserProfile;
import com.flatsync.profile.repository.UserProfileRepository;
import com.flatsync.user.entity.User;
import com.flatsync.user.enums.AccountStatus;
import com.flatsync.user.enums.Role;
import com.flatsync.user.repository.UserRepository;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/admin/analytics")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
@Tag(name = "Admin — Platform Analytics", description = "Aggregate non-private platform metrics using real database records")
@SecurityRequirement(name = "bearerAuth")
public class AdminAnalyticsController {

    private final UserRepository userRepository;
    private final UserProfileRepository profileRepository;
    private final ListingRepository listingRepository;
    private final ListingRevisionRepository revisionRepository;
    private final FlatmateDiscoveryProfileRepository flatmateProfileRepository;
    private final ConnectionRequestRepository connectionRepository;
    private final HouseholdRepository householdRepository;
    private final HouseholdMemberRepository memberRepository;
    private final UserReportRepository reportRepository;

    @GetMapping("/users")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponseDTO<Map<String, Object>>> users(@RequestParam(defaultValue = "30") int days) {
        Instant cutoff = Instant.now().minus(Duration.ofDays(Math.min(365, Math.max(1, days))));
        List<User> users = userRepository.findAll().stream().filter(u -> u.getRole() == Role.USER).toList();
        List<UUID> uids = users.stream().map(User::getId).toList();
        List<UserProfile> profiles = uids.isEmpty() ? List.of() : profileRepository.findAllByUserIdInWithUser(uids);

        long onboarded = profiles.stream().filter(UserProfile::isOnboardingCompleted).count();
        Map<String, Long> byCity = profiles.stream()
                .filter(p -> p.getCurrentCity() != null && !p.getCurrentCity().isBlank())
                .collect(Collectors.groupingBy(p -> p.getCurrentCity().trim(), Collectors.counting()));

        List<Map<String, Object>> cities = byCity.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed()).limit(10)
                .map(e -> Map.<String, Object>of("city", e.getKey(), "count", e.getValue())).toList();

        return ok(Map.of(
                "totalUsers", users.size(),
                "newRegistrations", users.stream().filter(u -> u.getCreatedAt() != null && !u.getCreatedAt().isBefore(cutoff)).count(),
                "verifiedAccounts", users.stream().filter(User::isEmailVerified).count(),
                "activeAccounts", users.stream().filter(u -> u.getAccountStatus() == AccountStatus.ACTIVE).count(),
                "suspendedAccounts", users.stream().filter(u -> u.getAccountStatus() == AccountStatus.SUSPENDED).count(),
                "onboardingCompleted", onboarded,
                "cityDistribution", cities
        ));
    }

    @GetMapping("/properties")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponseDTO<Map<String, Object>>> properties() {
        List<FlatListing> all = listingRepository.findAll();
        Map<String, Long> statuses = all.stream().collect(Collectors.groupingBy(l -> l.getStatus().name(), Collectors.counting()));

        List<UUID> revIds = all.stream()
                .map(l -> l.getPublishedRevisionId() != null ? l.getPublishedRevisionId() : l.getDraftRevisionId())
                .filter(Objects::nonNull).toList();
        Map<String, List<BigDecimal>> rentByCity = new HashMap<>();
        Map<String, Long> types = new HashMap<>();
        if (!revIds.isEmpty()) {
            for (FlatListingRevision rev : revisionRepository.findSummariesByIds(revIds)) {
                if (rev.getPropertyType() != null) types.merge(rev.getPropertyType().name(), 1L, Long::sum);
                if (rev.getLocation() != null && rev.getLocation().getCity() != null
                        && rev.getPricing() != null && rev.getPricing().getMonthlyRent() != null) {
                    rentByCity.computeIfAbsent(rev.getLocation().getCity().trim(), k -> new ArrayList<>())
                            .add(rev.getPricing().getMonthlyRent());
                }
            }
        }
        List<Map<String, Object>> avgRent = rentByCity.entrySet().stream()
                .map(e -> {
                    BigDecimal sum = e.getValue().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
                    BigDecimal avg = sum.divide(BigDecimal.valueOf(e.getValue().size()), 0, RoundingMode.HALF_UP);
                    return Map.<String, Object>of("city", e.getKey(), "avgRent", avg, "listings", e.getValue().size());
                })
                .sorted(Comparator.comparingInt((Map<String, Object> m) -> (int) m.get("listings")).reversed())
                .limit(10).toList();

        return ok(Map.of(
                "totalListings", all.size(),
                "activeListings", statuses.getOrDefault("ACTIVE", 0L),
                "occupiedListings", statuses.getOrDefault("OCCUPIED", 0L),
                "pausedListings", statuses.getOrDefault("PAUSED", 0L),
                "expiredListings", statuses.getOrDefault("EXPIRED", 0L),
                "statuses", statuses,
                "categories", types,
                "avgRentByCity", avgRent
        ));
    }

    @GetMapping("/flatmates")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponseDTO<Map<String, Object>>> flatmates() {
        long visibleProfiles = flatmateProfileRepository.findAll().stream()
                .filter(p -> p.getVisibility() == DiscoveryVisibility.VISIBLE).count();
        var conns = connectionRepository.findAll();
        long totalReqs = conns.size();
        long accepted = conns.stream().filter(c -> c.getStatus() == ConnectionStatus.ACCEPTED).count();
        Double acceptanceRate = totalReqs > 0 ? Math.round((accepted * 10000.0) / totalReqs) / 100.0 : null;
        return ok(Map.of(
                "visibleProfiles", visibleProfiles,
                "connectionRequests", totalReqs,
                "acceptedConnections", accepted,
                "acceptanceRatePct", acceptanceRate != null ? acceptanceRate : 0.0
        ));
    }

    @GetMapping("/households")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponseDTO<Map<String, Object>>> households() {
        List<Household> all = householdRepository.findAll();
        long active = all.stream().filter(h -> h.getStatus() == HouseholdStatus.ACTIVE).count();
        double avgOcc = 0.0;
        if (active > 0) {
            long totalActiveMembers = all.stream()
                    .filter(h -> h.getStatus() == HouseholdStatus.ACTIVE)
                    .mapToLong(h -> memberRepository.countByHouseholdIdAndMembershipStatus(h.getId(), MembershipStatus.ACTIVE))
                    .sum();
            avgOcc = Math.round((totalActiveMembers * 100.0) / active) / 100.0;
        }
        return ok(Map.of(
                "totalHouseholds", all.size(),
                "activeHouseholds", active,
                "averageOccupancy", avgOcc
        ));
    }

    @GetMapping("/moderation")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponseDTO<Map<String, Object>>> moderation() {
        List<UserReport> reports = reportRepository.findAll();
        long pending = reports.stream().filter(r -> r.getStatus() == ReportStatus.PENDING || r.getStatus() == ReportStatus.UNDER_REVIEW).count();
        long resolved = reports.stream().filter(r -> r.getStatus() == ReportStatus.RESOLVED || r.getStatus() == ReportStatus.DISMISSED).count();
        Map<String, Long> byCategory = reports.stream().collect(Collectors.groupingBy(r -> r.getReason().name(), Collectors.counting()));

        List<Long> resMinutes = reports.stream()
                .filter(r -> r.getResolvedAt() != null && r.getCreatedAt() != null)
                .map(r -> Duration.between(r.getCreatedAt(), r.getResolvedAt()).toMinutes())
                .toList();
        double avgResHours = resMinutes.isEmpty() ? 0.0
                : Math.round((resMinutes.stream().mapToLong(Long::longValue).average().orElse(0.0) / 60.0) * 10.0) / 10.0;

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("totalReports", reports.size());
        out.put("pendingReports", pending);
        out.put("resolvedReports", resolved);
        out.put("byCategory", byCategory);
        out.put("avgResolutionHours", avgResHours);
        return ok(out);
    }

    private ResponseEntity<ApiResponseDTO<Map<String, Object>>> ok(Map<String, Object> body) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore().cachePrivate())
                .body(ApiResponseDTO.ok("Analytics fetched", body));
    }
}
