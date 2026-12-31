package com.flatsync.admin.dashboard.controller;

import com.flatsync.admin.audit.service.AdminAuditService;
import com.flatsync.admin.management.repository.AdminInvitationRepository;
import com.flatsync.common.responsedtos.ApiResponseDTO;
import com.flatsync.household.enums.HouseholdStatus;
import com.flatsync.household.repository.HouseholdRepository;
import com.flatsync.listing.entity.FlatListing;
import com.flatsync.listing.entity.FlatListingRevision;
import com.flatsync.listing.enums.ListingStatus;
import com.flatsync.listing.repository.ListingRepository;
import com.flatsync.listing.repository.ListingRevisionRepository;
import com.flatsync.moderation.entity.UserReport;
import com.flatsync.moderation.enums.ReportStatus;
import com.flatsync.moderation.repository.UserReportRepository;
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
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/admin/dashboard")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
@Tag(name = "Admin — Dashboard", description = "Platform overview metrics, 4 analytics charts, pending actions, and recent admin activity")
@SecurityRequirement(name = "bearerAuth")
public class AdminDashboardController {

    private final UserRepository userRepository;
    private final ListingRepository listingRepository;
    private final ListingRevisionRepository revisionRepository;
    private final HouseholdRepository householdRepository;
    private final UserReportRepository reportRepository;
    private final AdminInvitationRepository invitationRepository;
    private final AdminAuditService auditService;

    @GetMapping
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponseDTO<Map<String, Object>>> getDashboard(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "30") int days
    ) {
        UUID adminId = UUID.fromString(jwt.getSubject());
        boolean isSuperAdmin = "SUPER_ADMIN".equals(jwt.getClaimAsString("role"));
        int safeDays = Math.min(365, Math.max(1, days));
        Instant now = Instant.now();
        Instant periodStart = now.minus(Duration.ofDays(safeDays));
        Instant prevStart = periodStart.minus(Duration.ofDays(safeDays));

        List<User> normalUsers = userRepository.findAll().stream().filter(u -> u.getRole() == Role.USER).toList();
        long totalUsers = normalUsers.size();
        long activeUsers = normalUsers.stream().filter(u -> u.getAccountStatus() == AccountStatus.ACTIVE).count();
        long newRegs = normalUsers.stream().filter(u -> u.getCreatedAt() != null && !u.getCreatedAt().isBefore(periodStart)).count();
        long prevRegs = normalUsers.stream().filter(u -> u.getCreatedAt() != null && !u.getCreatedAt().isBefore(prevStart) && u.getCreatedAt().isBefore(periodStart)).count();

        List<FlatListing> listings = listingRepository.findAll();
        long activeListings = listings.stream()
                .filter(l -> l.getStatus() == ListingStatus.ACTIVE && "CLEAR".equals(l.getModerationStatus())).count();
        long activeHouseholds = householdRepository.findAll().stream()
                .filter(h -> h.getStatus() == HouseholdStatus.ACTIVE).count();

        List<UserReport> reports = reportRepository.findAll();
        long pendingReports = reports.stream()
                .filter(r -> r.getStatus() == ReportStatus.PENDING || r.getStatus() == ReportStatus.UNDER_REVIEW).count();

        // Chart 1: User growth over selected days (grouped by date)
        Map<LocalDate, Long> regByDay = normalUsers.stream()
                .filter(u -> u.getCreatedAt() != null && !u.getCreatedAt().isBefore(periodStart))
                .collect(Collectors.groupingBy(u -> u.getCreatedAt().atZone(ZoneOffset.UTC).toLocalDate(), Collectors.counting()));
        List<Map<String, Object>> userGrowth = regByDay.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(e -> Map.<String, Object>of("date", e.getKey().toString(), "count", e.getValue()))
                .toList();

        // Chart 2: Property listing status distribution
        Map<String, Long> statusCounts = listings.stream()
                .collect(Collectors.groupingBy(l -> l.getStatus().name(), Collectors.counting()));
        List<Map<String, Object>> listingStatuses = statusCounts.entrySet().stream()
                .map(e -> Map.<String, Object>of("status", e.getKey(), "count", e.getValue()))
                .toList();

        // Chart 3: Top cities by active property listings
        List<UUID> activeRevIds = listings.stream()
                .filter(l -> l.getStatus() == ListingStatus.ACTIVE && "CLEAR".equals(l.getModerationStatus()))
                .map(FlatListing::getPublishedRevisionId).filter(Objects::nonNull).toList();
        Map<String, Long> cityCounts = new HashMap<>();
        if (!activeRevIds.isEmpty()) {
            for (FlatListingRevision rev : revisionRepository.findSummariesByIds(activeRevIds)) {
                if (rev.getLocation() != null && rev.getLocation().getCity() != null && !rev.getLocation().getCity().isBlank()) {
                    cityCounts.merge(rev.getLocation().getCity().trim(), 1L, Long::sum);
                }
            }
        }
        List<Map<String, Object>> topCities = cityCounts.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(6)
                .map(e -> Map.<String, Object>of("city", e.getKey(), "count", e.getValue()))
                .toList();

        // Chart 4: Reports overview
        Map<String, Long> reportOverview = new LinkedHashMap<>();
        reportOverview.put("OPEN", reports.stream().filter(r -> r.getStatus() == ReportStatus.PENDING).count());
        reportOverview.put("UNDER_REVIEW", reports.stream().filter(r -> r.getStatus() == ReportStatus.UNDER_REVIEW).count());
        reportOverview.put("RESOLVED", reports.stream().filter(r -> r.getStatus() == ReportStatus.RESOLVED).count());
        reportOverview.put("DISMISSED", reports.stream().filter(r -> r.getStatus() == ReportStatus.DISMISSED).count());

        // Pending administrative actions
        long highPriorityReports = reports.stream()
                .filter(r -> (r.getStatus() == ReportStatus.PENDING || r.getStatus() == ReportStatus.UNDER_REVIEW)
                        && ("HIGH".equals(r.getPriority()) || "URGENT".equals(r.getPriority()))).count();
        long expiringInvitations = isSuperAdmin
                ? invitationRepository.findPendingExpiringBefore(now.plus(Duration.ofHours(12))).size()
                : 0L;

        Map<String, Object> metrics = new LinkedHashMap<>();
        metrics.put("totalUsers", totalUsers);
        metrics.put("activeUsers", activeUsers);
        metrics.put("activeListings", activeListings);
        metrics.put("activeHouseholds", activeHouseholds);
        metrics.put("pendingReports", pendingReports);
        metrics.put("newRegistrations", newRegs);
        metrics.put("previousRegistrations", prevRegs);
        metrics.put("registrationChangePct", prevRegs > 0 ? Math.round(((newRegs - prevRegs) * 10000.0) / prevRegs) / 100.0 : null);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("days", safeDays);
        payload.put("metrics", metrics);
        payload.put("userGrowth", userGrowth);
        payload.put("listingStatuses", listingStatuses);
        payload.put("topCities", topCities);
        payload.put("reportsOverview", reportOverview);
        payload.put("pendingActions", Map.of(
                "highPriorityReports", highPriorityReports,
                "pendingInvestigations", pendingReports,
                "expiringInvitations", expiringInvitations
        ));
        payload.put("recentActivity", auditService.getRecentActivity(adminId, isSuperAdmin));

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore().cachePrivate())
                .body(ApiResponseDTO.ok("Admin dashboard fetched", payload));
    }

    @GetMapping("/summary")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponseDTO<Map<String, Object>>> summary(@AuthenticationPrincipal Jwt jwt) {
        return getDashboard(jwt, 30);
    }
}
