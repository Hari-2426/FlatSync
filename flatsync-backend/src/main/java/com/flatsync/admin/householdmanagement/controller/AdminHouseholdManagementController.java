package com.flatsync.admin.householdmanagement.controller;

import com.flatsync.admin.householdmanagement.responsedtos.AdminHouseholdDTO;
import com.flatsync.common.responsedtos.ApiResponseDTO;
import com.flatsync.exception.ResourceNotFoundException;
import com.flatsync.household.entity.Household;
import com.flatsync.household.entity.HouseholdMember;
import com.flatsync.household.enums.HouseholdRole;
import com.flatsync.household.enums.MembershipStatus;
import com.flatsync.household.repository.HouseholdMemberRepository;
import com.flatsync.household.repository.HouseholdRepository;
import com.flatsync.moderation.repository.UserReportRepository;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/households")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','SUPER_ADMIN')")
@Tag(name = "Admin — Household Management", description = "Privacy-safe household metadata inspection (no private chats, balances, or preferences)")
@SecurityRequirement(name = "bearerAuth")
public class AdminHouseholdManagementController {

    private final HouseholdRepository householdRepository;
    private final HouseholdMemberRepository memberRepository;
    private final UserReportRepository reportRepository;

    @GetMapping
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponseDTO<Page<AdminHouseholdDTO>>> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size
    ) {
        String q = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
        String cityF = (city == null || city.isBlank() || "ALL".equalsIgnoreCase(city)) ? null : city.trim().toLowerCase(Locale.ROOT);
        String stF = (status == null || status.isBlank() || "ALL".equalsIgnoreCase(status)) ? null : status.trim().toUpperCase(Locale.ROOT);

        Map<UUID, Long> reportCounts = new HashMap<>();
        reportRepository.findAll().forEach(r -> {
            if ("HOUSEHOLD".equals(r.getTargetType()) && r.getTargetId() != null) {
                reportCounts.merge(r.getTargetId(), 1L, Long::sum);
            }
        });

        List<AdminHouseholdDTO> all = householdRepository.findAll().stream()
                .filter(h -> stF == null || h.getStatus().name().equals(stF))
                .filter(h -> cityF == null || (h.getCity() != null && h.getCity().toLowerCase(Locale.ROOT).contains(cityF)))
                .filter(h -> q.isEmpty() || h.getName().toLowerCase(Locale.ROOT).contains(q)
                        || (h.getLocality() != null && h.getLocality().toLowerCase(Locale.ROOT).contains(q)))
                .sorted(Comparator.comparing(Household::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(h -> toDto(h, reportCounts.getOrDefault(h.getId(), 0L)))
                .toList();

        int safeSize = Math.min(100, Math.max(1, size));
        int from = Math.min(page * safeSize, all.size());
        int to = Math.min(from + safeSize, all.size());
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore().cachePrivate())
                .body(ApiResponseDTO.ok("Households fetched", new PageImpl<>(all.subList(from, to), PageRequest.of(Math.max(0, page), safeSize), all.size())));
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponseDTO<AdminHouseholdDTO>> get(@PathVariable UUID id) {
        Household h = householdRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("HOUSEHOLD_NOT_FOUND", "Household not found."));
        long reports = reportRepository.findAll().stream()
                .filter(r -> "HOUSEHOLD".equals(r.getTargetType()) && id.equals(r.getTargetId())).count();
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore().cachePrivate())
                .body(ApiResponseDTO.ok("Household fetched", toDto(h, reports)));
    }

    private AdminHouseholdDTO toDto(Household h, long reports) {
        List<HouseholdMember> active = memberRepository.findActiveByHouseholdIdWithUser(h.getId());
        String adminName = active.stream()
                .filter(m -> m.getRole() == HouseholdRole.ADMIN)
                .map(m -> m.getUser().getFullName())
                .findFirst().orElse("—");
        int count = (int) memberRepository.countByHouseholdIdAndMembershipStatus(h.getId(), MembershipStatus.ACTIVE);
        return AdminHouseholdDTO.builder()
                .id(h.getId())
                .name(h.getName())
                .city(h.getCity())
                .locality(h.getLocality())
                .adminName(adminName)
                .activeMembers(count)
                .maximumMembers(h.getMaximumMembers())
                .status(h.getStatus().name())
                .linkedListingId(h.getLinkedListing() != null ? h.getLinkedListing().getId() : null)
                .createdAt(h.getCreatedAt())
                .reportCount(reports)
                .build();
    }
}
