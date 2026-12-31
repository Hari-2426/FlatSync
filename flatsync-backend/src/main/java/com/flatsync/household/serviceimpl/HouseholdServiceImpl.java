package com.flatsync.household.serviceimpl;

import com.flatsync.authentication.exception.ConflictException;
import com.flatsync.balance.service.BalanceService;
import com.flatsync.exception.BadRequestException;
import com.flatsync.exception.ForbiddenException;
import com.flatsync.exception.ResourceNotFoundException;
import com.flatsync.flatmate.entity.FlatmateDiscoveryProfile;
import com.flatsync.flatmate.repository.FlatmateDiscoveryProfileRepository;
import com.flatsync.household.entity.Household;
import com.flatsync.household.entity.HouseholdAdminTransfer;
import com.flatsync.household.entity.HouseholdMember;
import com.flatsync.household.enums.HouseholdActivityType;
import com.flatsync.household.enums.HouseholdRole;
import com.flatsync.household.enums.HouseholdStatus;
import com.flatsync.household.enums.InvitationStatus;
import com.flatsync.household.enums.JoinRequestStatus;
import com.flatsync.household.enums.MembershipStatus;
import com.flatsync.household.event.HouseholdArchivedEvent;
import com.flatsync.household.exception.HouseholdNotFoundException;
import com.flatsync.household.repository.HouseholdAdminTransferRepository;
import com.flatsync.household.repository.HouseholdInvitationRepository;
import com.flatsync.household.repository.HouseholdJoinRequestRepository;
import com.flatsync.household.repository.HouseholdMemberRepository;
import com.flatsync.household.repository.HouseholdRepository;
import com.flatsync.household.requestdtos.CreateHouseholdRequestDTO;
import com.flatsync.household.requestdtos.UpdateHouseholdRequestDTO;
import com.flatsync.household.responsedtos.AdminTransferResponseDTO;
import com.flatsync.household.responsedtos.HouseholdMemberResponseDTO;
import com.flatsync.household.responsedtos.HouseholdResponseDTO;
import com.flatsync.household.responsedtos.HouseholdSummaryResponseDTO;
import com.flatsync.household.service.HouseholdActivityService;
import com.flatsync.household.service.HouseholdRuleService;
import com.flatsync.household.service.HouseholdService;
import com.flatsync.household.validator.HouseholdValidator;
import com.flatsync.listing.entity.FlatListing;
import com.flatsync.listing.entity.FlatListingRevision;
import com.flatsync.listing.entity.ListingRevisionImage;
import com.flatsync.listing.enums.ListingStatus;
import com.flatsync.listing.repository.ListingRepository;
import com.flatsync.listing.repository.ListingRevisionImageRepository;
import com.flatsync.listing.repository.ListingRevisionRepository;
import com.flatsync.profile.entity.UserProfile;
import com.flatsync.profile.repository.UserProfileRepository;
import com.flatsync.user.entity.User;
import com.flatsync.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class HouseholdServiceImpl implements HouseholdService {

    private final HouseholdRepository householdRepository;
    private final HouseholdMemberRepository memberRepository;
    private final HouseholdInvitationRepository invitationRepository;
    private final HouseholdJoinRequestRepository joinRequestRepository;
    private final HouseholdAdminTransferRepository transferRepository;
    private final ListingRepository listingRepository;
    private final ListingRevisionRepository revisionRepository;
    private final ListingRevisionImageRepository revisionImageRepository;
    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;
    private final FlatmateDiscoveryProfileRepository discoveryProfileRepository;
    private final HouseholdRuleService ruleService;
    private final HouseholdActivityService activityService;
    private final HouseholdValidator validator;
    private final BalanceService balanceService;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    @Transactional(readOnly = true)
    public HouseholdResponseDTO getMyHousehold(UUID userId) {
        return memberRepository.findActiveByUserId(userId)
                .map(hm -> buildResponse(hm.getHousehold(), userId, hm.getRole()))
                .orElse(null);
    }

    @Override
    @Transactional(readOnly = true)
    public HouseholdResponseDTO getHousehold(UUID userId, UUID householdId) {
        HouseholdMember hm = memberRepository
                .findByHouseholdIdAndUserIdAndMembershipStatus(householdId, userId, MembershipStatus.ACTIVE)
                .orElseThrow(() -> new ForbiddenException("NOT_HOUSEHOLD_MEMBER", "You do not have access to this household."));
        Household h = householdRepository.findByIdWithListing(householdId)
                .orElseThrow(() -> new HouseholdNotFoundException("Household not found."));
        return buildResponse(h, userId, hm.getRole());
    }

    @Override
    @Transactional
    public HouseholdResponseDTO createHousehold(UUID userId, CreateHouseholdRequestDTO request) {
        User user = userRepository.findByIdForUpdate(userId)
                .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "User account not found."));

        if (memberRepository.existsByUserIdAndMembershipStatus(userId, MembershipStatus.ACTIVE)) {
            throw new ConflictException("ALREADY_IN_HOUSEHOLD",
                    "You already belong to an active household. Leave it before creating another.");
        }

        FlatListing linkedListing = null;
        if (request.getLinkedListingId() != null) {
            linkedListing = validateEligibleListingForOwner(userId, request.getLinkedListingId(), null);
        }

        Household household = Household.builder()
                .name(validator.requireClean(request.getName(), "Flat name", 120))
                .createdBy(user)
                .linkedListing(linkedListing)
                .allowListingApplications(linkedListing != null && Boolean.TRUE.equals(request.getAllowListingApplications()))
                .city(validator.requireClean(request.getCity(), "City", 100))
                .locality(validator.requireClean(request.getLocality(), "Locality", 120))
                .propertyType(validator.validateOptionalPropertyType(request.getPropertyType()))
                .bhkConfiguration(validator.validateBhk(request.getBhkConfiguration()))
                .furnishingStatus(validator.validateOptionalFurnishing(request.getFurnishingStatus()))
                .maximumMembers(request.getMaximumMembers())
                .description(validator.cleanOptional(request.getDescription(), 600))
                .status(HouseholdStatus.ACTIVE)
                .build();
        household = householdRepository.saveAndFlush(household);

        memberRepository.saveAndFlush(HouseholdMember.builder()
                .household(household)
                .user(user)
                .role(HouseholdRole.ADMIN)
                .membershipStatus(MembershipStatus.ACTIVE)
                .joinedAt(Instant.now())
                .build());

        activityService.record(household.getId(), userId, HouseholdActivityType.HOUSEHOLD_CREATED, household.getId(), Map.of());
        if (linkedListing != null) {
            activityService.record(household.getId(), userId, HouseholdActivityType.LISTING_LINKED, linkedListing.getId(), Map.of());
        }
        return buildResponse(household, userId, HouseholdRole.ADMIN);
    }

    @Override
    @Transactional
    public HouseholdResponseDTO updateHousehold(UUID adminId, UUID householdId, UpdateHouseholdRequestDTO request) {
        Household household = householdRepository.findByIdForUpdate(householdId)
                .orElseThrow(() -> new HouseholdNotFoundException("Household not found."));
        if (household.getStatus() != HouseholdStatus.ACTIVE) {
            throw new BadRequestException("HOUSEHOLD_ARCHIVED", "Archived households cannot be modified.");
        }
        memberRepository.findByHouseholdIdAndUserIdAndMembershipStatus(householdId, adminId, MembershipStatus.ACTIVE)
                .filter(m -> m.getRole() == HouseholdRole.ADMIN)
                .orElseThrow(() -> new ForbiddenException("ADMIN_REQUIRED", "Only the household admin can edit household details."));

        if (request.getName() != null) {
            household.setName(validator.requireClean(request.getName(), "Flat name", 120));
        }
        if (request.getCity() != null) {
            household.setCity(validator.requireClean(request.getCity(), "City", 100));
        }
        if (request.getLocality() != null) {
            household.setLocality(validator.requireClean(request.getLocality(), "Locality", 120));
        }
        if (request.getBhkConfiguration() != null) {
            household.setBhkConfiguration(validator.validateBhk(request.getBhkConfiguration()));
        }
        if (request.getPropertyType() != null) {
            household.setPropertyType(validator.validateOptionalPropertyType(request.getPropertyType()));
        }
        if (request.getFurnishingStatus() != null) {
            household.setFurnishingStatus(validator.validateOptionalFurnishing(request.getFurnishingStatus()));
        }
        if (request.getDescription() != null) {
            household.setDescription(validator.cleanOptional(request.getDescription(), 600));
        }
        if (request.getMaximumMembers() != null) {
            long activeCount = memberRepository.countByHouseholdIdAndMembershipStatus(householdId, MembershipStatus.ACTIVE);
            if (request.getMaximumMembers() < activeCount) {
                throw new BadRequestException("CAPACITY_BELOW_OCCUPANCY",
                        "Maximum members cannot be lower than current active members (" + activeCount + ").");
            }
            household.setMaximumMembers(request.getMaximumMembers());
        }
        if (Boolean.TRUE.equals(request.getClearLinkedListing())) {
            household.setLinkedListing(null);
            household.setAllowListingApplications(false);
            activityService.record(householdId, adminId, HouseholdActivityType.LISTING_UNLINKED, null, Map.of());
        } else if (request.getLinkedListingId() != null) {
            FlatListing listing = validateEligibleListingForOwner(adminId, request.getLinkedListingId(), householdId);
            household.setLinkedListing(listing);
            activityService.record(householdId, adminId, HouseholdActivityType.LISTING_LINKED, listing.getId(), Map.of());
        }
        if (request.getAllowListingApplications() != null) {
            household.setAllowListingApplications(household.getLinkedListing() != null && request.getAllowListingApplications());
        }

        household = householdRepository.saveAndFlush(household);
        activityService.record(householdId, adminId, HouseholdActivityType.HOUSEHOLD_UPDATED, householdId, Map.of());
        return buildResponse(household, adminId, HouseholdRole.ADMIN);
    }

    @Override
    @Transactional
    public void archiveHousehold(UUID adminId, UUID householdId) {
        Household household = householdRepository.findByIdForUpdate(householdId)
                .orElseThrow(() -> new HouseholdNotFoundException("Household not found."));
        HouseholdMember admin = memberRepository
                .findByHouseholdIdAndUserIdAndMembershipStatus(householdId, adminId, MembershipStatus.ACTIVE)
                .filter(m -> m.getRole() == HouseholdRole.ADMIN)
                .orElseThrow(() -> new ForbiddenException("ADMIN_REQUIRED", "Only the household admin can archive this household."));

        long activeCount = memberRepository.countByHouseholdIdAndMembershipStatus(householdId, MembershipStatus.ACTIVE);
        if (activeCount > 1) {
            throw new BadRequestException("HOUSEHOLD_NOT_EMPTY",
                    "Transfer administration or remove other members before archiving this household.");
        }
        balanceService.assertHouseholdCanArchive(householdId);

        Instant now = Instant.now();
        admin.setMembershipStatus(MembershipStatus.LEFT);
        admin.setLeftAt(now);
        memberRepository.saveAndFlush(admin);

        // Revoke active invitations
        invitationRepository.findByHouseholdIdAndStatus(householdId, InvitationStatus.ACTIVE).forEach(inv -> {
            inv.setStatus(InvitationStatus.REVOKED);
            inv.setRevokedAt(now);
            invitationRepository.save(inv);
        });

        household.setStatus(HouseholdStatus.ARCHIVED);
        household.setArchivedAt(now);
        household.setAllowListingApplications(false);
        householdRepository.saveAndFlush(household);

        activityService.record(householdId, adminId, HouseholdActivityType.HOUSEHOLD_ARCHIVED, householdId, Map.of());
        eventPublisher.publishEvent(new HouseholdArchivedEvent(householdId, adminId));
    }

    @Override
    @Transactional(readOnly = true)
    public HouseholdSummaryResponseDTO getSummaryByLinkedListing(UUID listingId) {
        return householdRepository.findByLinkedListingIdAndStatus(listingId, HouseholdStatus.ACTIVE)
                .map(h -> {
                    int active = (int) memberRepository.countByHouseholdIdAndMembershipStatus(h.getId(), MembershipStatus.ACTIVE);
                    return HouseholdSummaryResponseDTO.builder()
                            .id(h.getId())
                            .name(h.getName())
                            .city(h.getCity())
                            .locality(h.getLocality())
                            .bhkConfiguration(h.getBhkConfiguration())
                            .activeMembers(active)
                            .maximumMembers(h.getMaximumMembers())
                            .availableSpaces(Math.max(0, h.getMaximumMembers() - active))
                            .status(h.getStatus())
                            .linkedListingId(listingId)
                            .allowListingApplications(h.isAllowListingApplications())
                            .build();
                })
                .orElse(null);
    }

    private FlatListing validateEligibleListingForOwner(UUID ownerId, UUID listingId, UUID currentHouseholdId) {
        FlatListing listing = listingRepository.findByIdWithOwner(listingId)
                .orElseThrow(() -> new ResourceNotFoundException("LISTING_NOT_FOUND", "Property listing not found."));
        if (!listing.getOwner().getId().equals(ownerId)) {
            throw new ForbiddenException("NOT_LISTING_OWNER", "You can only link your own property listing.");
        }
        if (listing.getStatus() == ListingStatus.REMOVED) {
            throw new BadRequestException("LISTING_REMOVED", "Removed listings cannot be linked to a household.");
        }
        householdRepository.findByLinkedListingIdAndStatus(listingId, HouseholdStatus.ACTIVE)
                .ifPresent(existing -> {
                    if (currentHouseholdId == null || !existing.getId().equals(currentHouseholdId)) {
                        throw new ConflictException("LISTING_ALREADY_LINKED",
                                "This property listing is already linked to another active household.");
                    }
                });
        return listing;
    }

    private HouseholdResponseDTO buildResponse(Household h, UUID viewerId, HouseholdRole myRole) {
        List<HouseholdMember> activeMembers = memberRepository.findActiveByHouseholdIdWithUser(h.getId());
        List<UUID> userIds = activeMembers.stream().map(m -> m.getUser().getId()).toList();
        Map<UUID, UserProfile> profileMap = new HashMap<>();
        Map<UUID, UUID> fdpMap = new HashMap<>();
        if (!userIds.isEmpty()) {
            for (UserProfile p : userProfileRepository.findAllByUserIdInWithUser(userIds)) {
                profileMap.put(p.getUser().getId(), p);
            }
            for (FlatmateDiscoveryProfile fdp : discoveryProfileRepository.findAllByUserIdInWithUser(userIds)) {
                fdpMap.put(fdp.getUser().getId(), fdp.getId());
            }
        }

        List<HouseholdMemberResponseDTO> memberDTOs = activeMembers.stream().map(m -> {
            User u = m.getUser();
            UserProfile p = profileMap.get(u.getId());
            String avatar = (p != null && p.getProfileImageKey() != null && !p.getProfileImageKey().isBlank())
                    ? "/api/v1/files/avatars/" + p.getProfileImageKey() : null;
            return HouseholdMemberResponseDTO.builder()
                    .id(m.getId())
                    .userId(u.getId())
                    .profileId(fdpMap.get(u.getId()))
                    .displayName(u.getFullName())
                    .avatarUrl(avatar)
                    .occupation(p != null && p.getOccupation() != null ? p.getOccupation().name() : null)
                    .role(m.getRole())
                    .status(m.getMembershipStatus())
                    .emailVerified(u.isEmailVerified())
                    .self(u.getId().equals(viewerId))
                    .joinedAt(m.getJoinedAt())
                    .build();
        }).toList();

        HouseholdResponseDTO.LinkedListingDTO linked = null;
        if (h.getLinkedListing() != null && h.getLinkedListing().getStatus() != ListingStatus.REMOVED) {
            FlatListing fl = h.getLinkedListing();
            UUID revId = fl.getPublishedRevisionId() != null ? fl.getPublishedRevisionId() : fl.getDraftRevisionId();
            FlatListingRevision rev = revId != null
                    ? revisionRepository.findSummariesByIds(List.of(revId)).stream().findFirst().orElse(null) : null;
            String cover = null;
            if (revId != null) {
                cover = revisionImageRepository.findAllByRevisionIdWithImage(revId).stream()
                        .filter(ListingRevisionImage::isCover)
                        .findFirst()
                        .map(ri -> "/api/v1/listings/" + fl.getId() + "/images/" + ri.getImage().getId())
                        .orElse(null);
            }
            linked = HouseholdResponseDTO.LinkedListingDTO.builder()
                    .listingId(fl.getId())
                    .listingTitle(rev != null ? rev.getListingTitle() : "Linked property")
                    .listingType(rev != null && rev.getListingType() != null ? rev.getListingType().name() : null)
                    .city(rev != null && rev.getLocation() != null ? rev.getLocation().getCity() : h.getCity())
                    .locality(rev != null && rev.getLocation() != null ? rev.getLocation().getLocality() : h.getLocality())
                    .monthlyRent(rev != null && rev.getPricing() != null ? rev.getPricing().getMonthlyRent() : null)
                    .pricingBasis(rev != null && rev.getPricing() != null && rev.getPricing().getPricingBasis() != null
                            ? rev.getPricing().getPricingBasis().name() : null)
                    .status(fl.getStatus().name())
                    .coverImageUrl(cover)
                    .build();
        }

        AdminTransferResponseDTO transferDTO = transferRepository.findPendingByHouseholdId(h.getId())
                .map(t -> AdminTransferResponseDTO.builder()
                        .id(t.getId())
                        .householdId(h.getId())
                        .householdName(h.getName())
                        .fromAdminId(t.getFromAdmin().getId())
                        .fromAdminName(t.getFromAdmin().getFullName())
                        .toMemberId(t.getToMember().getId())
                        .toMemberName(t.getToMember().getFullName())
                        .status(t.getStatus())
                        .expiresAt(t.getExpiresAt())
                        .createdAt(t.getCreatedAt())
                        .build())
                .orElse(null);

        long pendingCount = myRole == HouseholdRole.ADMIN
                ? joinRequestRepository.countByHouseholdIdAndStatus(h.getId(), JoinRequestStatus.PENDING) : 0L;

        int activeCount = memberDTOs.size();
        return HouseholdResponseDTO.builder()
                .id(h.getId())
                .name(h.getName())
                .city(h.getCity())
                .locality(h.getLocality())
                .propertyType(h.getPropertyType())
                .bhkConfiguration(h.getBhkConfiguration())
                .furnishingStatus(h.getFurnishingStatus())
                .maximumMembers(h.getMaximumMembers())
                .activeMembers(activeCount)
                .availableSpaces(Math.max(0, h.getMaximumMembers() - activeCount))
                .description(h.getDescription())
                .status(h.getStatus())
                .myRole(myRole)
                .pendingJoinRequestsCount(pendingCount)
                .linkedListing(linked)
                .allowListingApplications(h.isAllowListingApplications())
                .members(memberDTOs)
                .rules(ruleService.getRules(viewerId, h.getId()))
                .pendingAdminTransfer(transferDTO)
                .createdAt(h.getCreatedAt())
                .updatedAt(h.getUpdatedAt())
                .build();
    }
}
