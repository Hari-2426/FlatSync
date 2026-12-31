package com.flatsync.admin.announcement.controller;

import com.flatsync.admin.announcement.entity.Announcement;
import com.flatsync.admin.announcement.repository.AnnouncementRepository;
import com.flatsync.admin.audit.enums.AuditOutcome;
import com.flatsync.admin.audit.service.AdminAuditService;
import com.flatsync.admin.configuration.service.PlatformSettingService;
import com.flatsync.common.responsedtos.ApiResponseDTO;
import com.flatsync.exception.BadRequestException;
import com.flatsync.exception.ResourceNotFoundException;
import com.flatsync.household.enums.MembershipStatus;
import com.flatsync.household.repository.HouseholdMemberRepository;
import com.flatsync.listing.repository.ListingRepository;
import com.flatsync.notification.enums.NotificationCategory;
import com.flatsync.notification.enums.NotificationPriority;
import com.flatsync.notification.enums.NotificationType;
import com.flatsync.notification.event.NotificationEvent;
import com.flatsync.profile.entity.UserProfile;
import com.flatsync.profile.enums.UserPurposeType;
import com.flatsync.profile.repository.UserProfileRepository;
import com.flatsync.profile.repository.UserPurposeRepository;
import com.flatsync.user.entity.User;
import com.flatsync.user.enums.AccountStatus;
import com.flatsync.user.enums.Role;
import com.flatsync.user.repository.UserRepository;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/admin/announcements")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
@Tag(name = "Admin — Announcements", description = "Draft, preview, publish, and archive in-app platform announcements")
@SecurityRequirement(name = "bearerAuth")
public class AdminAnnouncementController {

    private final AnnouncementRepository announcementRepository;
    private final UserRepository userRepository;
    private final UserProfileRepository profileRepository;
    private final UserPurposeRepository purposeRepository;
    private final ListingRepository listingRepository;
    private final HouseholdMemberRepository memberRepository;
    private final PlatformSettingService settingService;
    private final AdminAuditService auditService;
    private final ApplicationEventPublisher eventPublisher;

    @Data
    public static class AnnouncementRequestDTO {
        @NotBlank @Size(max = 160) private String title;
        @NotBlank @Size(max = 2000) private String content;
        @NotBlank private String audienceType;
        private String audienceCities;
        private String priority = "NORMAL";
        private Instant expiresAt;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponseDTO<Page<Announcement>>> list(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size
    ) {
        PageRequest pr = PageRequest.of(Math.max(0, page), Math.min(100, Math.max(1, size)));
        Page<Announcement> p = (status != null && !status.isBlank() && !"ALL".equalsIgnoreCase(status))
                ? announcementRepository.findByStatusOrderByCreatedAtDesc(status.trim().toUpperCase(Locale.ROOT), pr)
                : announcementRepository.findAllByOrderByCreatedAtDesc(pr);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore().cachePrivate())
                .body(ApiResponseDTO.ok("Announcements fetched", p));
    }

    @PostMapping
    @Transactional
    public ResponseEntity<ApiResponseDTO<Announcement>> create(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody AnnouncementRequestDTO req
    ) {
        UUID adminId = UUID.fromString(jwt.getSubject());
        int defaultDays = settingService.getIntSetting("default_announcement_expiry_days", 30);
        List<UUID> targets = resolveAudience(req.getAudienceType(), req.getAudienceCities());

        Announcement a = announcementRepository.save(Announcement.builder()
                .title(req.getTitle().trim())
                .content(req.getContent().trim())
                .audienceType(req.getAudienceType().trim().toUpperCase(Locale.ROOT))
                .audienceCities(req.getAudienceCities())
                .priority(normalizePriority(req.getPriority()))
                .status("DRAFT")
                .estimatedCount(targets.size())
                .createdBy(adminId)
                .expiresAt(req.getExpiresAt() != null ? req.getExpiresAt() : Instant.now().plus(Duration.ofDays(defaultDays)))
                .build());
        return ResponseEntity.ok(ApiResponseDTO.ok("Draft created", a));
    }

    @PutMapping("/{id}")
    @Transactional
    public ResponseEntity<ApiResponseDTO<Announcement>> update(
            @PathVariable UUID id,
            @Valid @RequestBody AnnouncementRequestDTO req
    ) {
        Announcement a = announcementRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("ANNOUNCEMENT_NOT_FOUND", "Announcement not found."));
        if (!"DRAFT".equals(a.getStatus())) {
            throw new BadRequestException("NOT_DRAFT", "Only draft announcements can be edited.");
        }
        a.setTitle(req.getTitle().trim());
        a.setContent(req.getContent().trim());
        a.setAudienceType(req.getAudienceType().trim().toUpperCase(Locale.ROOT));
        a.setAudienceCities(req.getAudienceCities());
        a.setPriority(normalizePriority(req.getPriority()));
        if (req.getExpiresAt() != null) a.setExpiresAt(req.getExpiresAt());
        a.setEstimatedCount(resolveAudience(a.getAudienceType(), a.getAudienceCities()).size());
        return ResponseEntity.ok(ApiResponseDTO.ok("Draft updated", announcementRepository.save(a)));
    }

    @PostMapping("/{id}/preview")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponseDTO<Map<String, Object>>> preview(@PathVariable UUID id) {
        Announcement a = announcementRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("ANNOUNCEMENT_NOT_FOUND", "Announcement not found."));
        int count = resolveAudience(a.getAudienceType(), a.getAudienceCities()).size();
        return ResponseEntity.ok(ApiResponseDTO.ok("Preview ready", Map.of(
                "announcement", a,
                "estimatedRecipients", count
        )));
    }

    @PostMapping("/{id}/publish")
    @Transactional
    public ResponseEntity<ApiResponseDTO<Announcement>> publish(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id
    ) {
        UUID adminId = UUID.fromString(jwt.getSubject());
        Announcement a = announcementRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("ANNOUNCEMENT_NOT_FOUND", "Announcement not found."));
        if (!"DRAFT".equals(a.getStatus())) {
            throw new BadRequestException("ALREADY_PUBLISHED", "Only draft announcements can be published.");
        }

        List<UUID> recipients = resolveAudience(a.getAudienceType(), a.getAudienceCities());
        NotificationPriority np = "URGENT".equals(a.getPriority()) ? NotificationPriority.HIGH : NotificationPriority.NORMAL;
        int delivered = 0;
        for (UUID uid : recipients) {
            eventPublisher.publishEvent(NotificationEvent.builder()
                    .recipientId(uid)
                    .type(NotificationType.SYSTEM_ANNOUNCEMENT)
                    .category(NotificationCategory.SYSTEM)
                    .priority(np)
                    .title(a.getTitle())
                    .message(a.getContent())
                    .referenceType("ANNOUNCEMENT")
                    .referenceId(a.getId())
                    .deduplicationKey("announcement:" + a.getId() + ":" + uid)
                    .build());
            delivered++;
        }

        a.setStatus("PUBLISHED");
        a.setPublishedAt(Instant.now());
        a.setEstimatedCount(recipients.size());
        a.setDeliveredCount(delivered);
        announcementRepository.save(a);

        auditService.record(adminId, "ANNOUNCEMENT_PUBLISHED", "ANNOUNCEMENT", id,
                Map.of("status", "DRAFT"), Map.of("status", "PUBLISHED", "delivered", delivered),
                a.getTitle(), AuditOutcome.SUCCESS);
        return ResponseEntity.ok(ApiResponseDTO.ok("Announcement published", a));
    }

    @PostMapping("/{id}/archive")
    @Transactional
    public ResponseEntity<ApiResponseDTO<Announcement>> archive(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID id
    ) {
        UUID adminId = UUID.fromString(jwt.getSubject());
        Announcement a = announcementRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("ANNOUNCEMENT_NOT_FOUND", "Announcement not found."));
        String prev = a.getStatus();
        a.setStatus("ARCHIVED");
        announcementRepository.save(a);
        auditService.record(adminId, "ANNOUNCEMENT_ARCHIVED", "ANNOUNCEMENT", id,
                Map.of("status", prev), Map.of("status", "ARCHIVED"), a.getTitle(), AuditOutcome.SUCCESS);
        return ResponseEntity.ok(ApiResponseDTO.ok("Announcement archived", a));
    }

    private List<UUID> resolveAudience(String audienceType, String citiesRaw) {
        List<User> eligible = userRepository.findAll().stream()
                .filter(u -> u.getRole() == Role.USER && u.getAccountStatus() == AccountStatus.ACTIVE)
                .toList();
        String type = audienceType.trim().toUpperCase(Locale.ROOT);
        if ("ALL_USERS".equals(type)) {
            return eligible.stream().map(User::getId).toList();
        }
        if ("PROPERTY_OWNERS".equals(type)) {
            Set<UUID> owners = listingRepository.findAll().stream().map(l -> l.getOwner().getId()).collect(Collectors.toSet());
            return eligible.stream().map(User::getId).filter(owners::contains).toList();
        }
        if ("HOUSEHOLD_MEMBERS".equals(type)) {
            return eligible.stream().map(User::getId)
                    .filter(id -> memberRepository.existsByUserIdAndMembershipStatus(id, MembershipStatus.ACTIVE)).toList();
        }
        if ("FINDING_FLAT".equals(type) || "FINDING_FLATMATE".equals(type)) {
            UserPurposeType pt = "FINDING_FLAT".equals(type) ? UserPurposeType.FIND_FLAT : UserPurposeType.FIND_FLATMATE;
            return eligible.stream().map(User::getId)
                    .filter(id -> purposeRepository.findAllByUserId(id).stream().anyMatch(p -> p.getPurpose() == pt))
                    .toList();
        }
        if ("SELECTED_CITIES".equals(type) && citiesRaw != null && !citiesRaw.isBlank()) {
            Set<String> cities = Arrays.stream(citiesRaw.split(","))
                    .map(s -> s.trim().toLowerCase(Locale.ROOT)).filter(s -> !s.isEmpty()).collect(Collectors.toSet());
            List<UUID> ids = eligible.stream().map(User::getId).toList();
            if (ids.isEmpty()) return List.of();
            return profileRepository.findAllByUserIdInWithUser(ids).stream()
                    .filter(p -> p.getCurrentCity() != null && cities.contains(p.getCurrentCity().trim().toLowerCase(Locale.ROOT)))
                    .map(p -> p.getUser().getId()).toList();
        }
        return List.of();
    }

    private String normalizePriority(String p) {
        if (p == null) return "NORMAL";
        String up = p.trim().toUpperCase(Locale.ROOT);
        return ("IMPORTANT".equals(up) || "URGENT".equals(up)) ? up : "NORMAL";
    }
}
