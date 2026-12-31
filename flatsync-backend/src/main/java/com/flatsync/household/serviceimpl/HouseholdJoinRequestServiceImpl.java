package com.flatsync.household.serviceimpl;

import com.flatsync.authentication.exception.ConflictException;
import com.flatsync.exception.BadRequestException;
import com.flatsync.exception.ForbiddenException;
import com.flatsync.exception.ResourceNotFoundException;
import com.flatsync.flatmate.entity.FlatmateDiscoveryProfile;
import com.flatsync.flatmate.repository.FlatmateDiscoveryProfileRepository;
import com.flatsync.groupcompatibility.service.GroupCompatibilityService;
import com.flatsync.household.constants.HouseholdConstants;
import com.flatsync.household.entity.Household;
import com.flatsync.household.entity.HouseholdInvitation;
import com.flatsync.household.entity.HouseholdJoinRequest;
import com.flatsync.household.entity.HouseholdMember;
import com.flatsync.household.enums.HouseholdActivityType;
import com.flatsync.household.enums.HouseholdRole;
import com.flatsync.household.enums.HouseholdStatus;
import com.flatsync.household.enums.InvitationStatus;
import com.flatsync.household.enums.JoinRequestStatus;
import com.flatsync.household.enums.MembershipStatus;
import com.flatsync.household.exception.HouseholdNotFoundException;
import com.flatsync.household.repository.HouseholdInvitationRepository;
import com.flatsync.household.repository.HouseholdJoinRequestRepository;
import com.flatsync.household.repository.HouseholdMemberRepository;
import com.flatsync.household.repository.HouseholdRepository;
import com.flatsync.household.requestdtos.JoinHouseholdRequestDTO;
import com.flatsync.household.requestdtos.ReviewJoinRequestDTO;
import com.flatsync.household.responsedtos.HouseholdJoinRequestResponseDTO;
import com.flatsync.household.service.HouseholdActivityService;
import com.flatsync.household.service.HouseholdJoinRequestService;
import com.flatsync.household.validator.HouseholdValidator;
import com.flatsync.moderation.repository.UserBlockRepository;
import com.flatsync.notification.enums.NotificationCategory;
import com.flatsync.notification.enums.NotificationPriority;
import com.flatsync.notification.enums.NotificationType;
import com.flatsync.notification.event.NotificationEvent;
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
public class HouseholdJoinRequestServiceImpl implements HouseholdJoinRequestService {

    private final HouseholdJoinRequestRepository joinRequestRepository;
    private final HouseholdRepository householdRepository;
    private final HouseholdMemberRepository memberRepository;
    private final HouseholdInvitationRepository invitationRepository;
    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;
    private final FlatmateDiscoveryProfileRepository discoveryProfileRepository;
    private final UserBlockRepository userBlockRepository;
    private final GroupCompatibilityService groupCompatibilityService;
    private final HouseholdActivityService activityService;
    private final HouseholdValidator validator;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    @Transactional
    public HouseholdJoinRequestResponseDTO submitJoinRequest(UUID applicantId, JoinHouseholdRequestDTO request) {
        User applicant = userRepository.findByIdForUpdate(applicantId)
                .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "User account not found."));

        if (memberRepository.existsByUserIdAndMembershipStatus(applicantId, MembershipStatus.ACTIVE)) {
            throw new ConflictException("ALREADY_IN_HOUSEHOLD",
                    "You already belong to an active household. Leave it before joining another.");
        }

        Household household;
        HouseholdInvitation invitation = null;

        if (request.getInvitationToken() != null && !request.getInvitationToken().isBlank()) {
            invitation = invitationRepository.findByTokenHashWithHousehold(
                    validator.hashSecret(request.getInvitationToken().trim()))
                    .orElseThrow(() -> new ResourceNotFoundException("INVALID_INVITATION", "Invitation not found."));
            assertInvitationUsable(applicantId, invitation);
            household = householdRepository.findByIdForUpdate(invitation.getHousehold().getId())
                    .orElseThrow(() -> new HouseholdNotFoundException("Household not found."));
        } else if (request.getInvitationCode() != null && !request.getInvitationCode().isBlank()) {
            invitation = invitationRepository.findByCodeHashWithHousehold(
                    validator.hashSecret(validator.normalizeCode(request.getInvitationCode())))
                    .orElseThrow(() -> new ResourceNotFoundException("INVALID_INVITATION", "Invitation code not found."));
            assertInvitationUsable(applicantId, invitation);
            household = householdRepository.findByIdForUpdate(invitation.getHousehold().getId())
                    .orElseThrow(() -> new HouseholdNotFoundException("Household not found."));
        } else if (request.getListingId() != null) {
            household = householdRepository.findByLinkedListingIdAndStatus(request.getListingId(), HouseholdStatus.ACTIVE)
                    .orElseThrow(() -> new HouseholdNotFoundException("No active household is linked to this listing."));
            if (!household.isAllowListingApplications()) {
                throw new ForbiddenException("APPLICATIONS_DISABLED",
                        "This household is not currently accepting applications via the listing.");
            }
            household = householdRepository.findByIdForUpdate(household.getId())
                    .orElseThrow(() -> new HouseholdNotFoundException("Household not found."));
        } else {
            throw new BadRequestException("MISSING_REFERENCE", "Provide an invitation code, link, or eligible listing.");
        }

        if (household.getStatus() != HouseholdStatus.ACTIVE) {
            throw new BadRequestException("HOUSEHOLD_ARCHIVED", "This household is archived.");
        }
        long activeCount = memberRepository.countByHouseholdIdAndMembershipStatus(household.getId(), MembershipStatus.ACTIVE);
        if (activeCount >= household.getMaximumMembers()) {
            throw new BadRequestException("HOUSEHOLD_FULL", "This household has no available spaces right now.");
        }
        if (joinRequestRepository.existsByHouseholdIdAndApplicantIdAndStatus(
                household.getId(), applicantId, JoinRequestStatus.PENDING)) {
            throw new ConflictException("REQUEST_ALREADY_PENDING", "You already have a pending request for this household.");
        }

        HouseholdMember admin = memberRepository
                .findByHouseholdIdAndRoleAndMembershipStatus(household.getId(), HouseholdRole.ADMIN, MembershipStatus.ACTIVE)
                .orElseThrow(() -> new ConflictException("NO_ADMIN", "Household admin is unavailable."));
        if (userBlockRepository.isBlockedEitherDirection(applicantId, admin.getUser().getId())) {
            throw new ForbiddenException("USER_BLOCKED", "You cannot apply to this household.");
        }

        HouseholdJoinRequest jr = joinRequestRepository.saveAndFlush(HouseholdJoinRequest.builder()
                .household(household)
                .applicant(applicant)
                .invitation(invitation)
                .message(validator.cleanOptional(request.getMessage(), 500))
                .status(JoinRequestStatus.PENDING)
                .build());

        eventPublisher.publishEvent(NotificationEvent.builder()
                .recipientId(admin.getUser().getId())
                .actorId(applicantId)
                .type(NotificationType.HOUSEHOLD_JOIN_REQUEST_RECEIVED)
                .category(NotificationCategory.HOUSEHOLD)
                .priority(NotificationPriority.HIGH)
                .title("New join request")
                .message(applicant.getFullName() + " requested to join " + household.getName() + ".")
                .referenceType(HouseholdConstants.REF_HOUSEHOLD_JOIN_REQUEST)
                .referenceId(jr.getId())
                .deduplicationKey("hh_jr:" + jr.getId())
                .build());

        return toDTO(jr, null, null, false);
    }

    @Override
    @Transactional(readOnly = true)
    public List<HouseholdJoinRequestResponseDTO> listForHousehold(UUID adminId, UUID householdId) {
        memberRepository.findByHouseholdIdAndUserIdAndMembershipStatus(householdId, adminId, MembershipStatus.ACTIVE)
                .filter(m -> m.getRole() == HouseholdRole.ADMIN)
                .orElseThrow(() -> new ForbiddenException("ADMIN_REQUIRED", "Only the household admin can review join requests."));

        List<HouseholdJoinRequest> list = joinRequestRepository.findPendingByHouseholdId(householdId);
        List<UUID> uids = list.stream().map(r -> r.getApplicant().getId()).toList();
        Map<UUID, UserProfile> pMap = new HashMap<>();
        Map<UUID, UUID> fdpMap = new HashMap<>();
        if (!uids.isEmpty()) {
            userProfileRepository.findAllByUserIdInWithUser(uids).forEach(p -> pMap.put(p.getUser().getId(), p));
            discoveryProfileRepository.findAllByUserIdInWithUser(uids).forEach(f -> fdpMap.put(f.getUser().getId(), f.getId()));
        }
        return list.stream()
                .map(r -> toDTO(r, pMap.get(r.getApplicant().getId()), fdpMap.get(r.getApplicant().getId()), true))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<HouseholdJoinRequestResponseDTO> listMyPending(UUID applicantId) {
        return joinRequestRepository.findPendingByApplicantId(applicantId).stream()
                .map(r -> toDTO(r, null, null, false))
                .toList();
    }

    @Override
    @Transactional
    public HouseholdJoinRequestResponseDTO reviewRequest(
            UUID adminId, UUID householdId, UUID requestId, ReviewJoinRequestDTO request) {
        // Lock household row FIRST to serialize concurrent approvals for the final vacancy!
        Household household = householdRepository.findByIdForUpdate(householdId)
                .orElseThrow(() -> new HouseholdNotFoundException("Household not found."));
        memberRepository.findByHouseholdIdAndUserIdAndMembershipStatus(householdId, adminId, MembershipStatus.ACTIVE)
                .filter(m -> m.getRole() == HouseholdRole.ADMIN)
                .orElseThrow(() -> new ForbiddenException("ADMIN_REQUIRED", "Only the household admin can review join requests."));

        HouseholdJoinRequest jr = joinRequestRepository.findByIdForUpdate(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("REQUEST_NOT_FOUND", "Join request not found."));
        if (!jr.getHousehold().getId().equals(householdId)) {
            throw new ResourceNotFoundException("REQUEST_NOT_FOUND", "Join request not found.");
        }
        if (jr.getStatus() != JoinRequestStatus.PENDING) {
            throw new ConflictException("INVALID_STATE", "This join request has already been processed.");
        }

        String action = request.getAction() == null ? "" : request.getAction().trim().toUpperCase();
        Instant now = Instant.now();
        User reviewer = userRepository.getReferenceById(adminId);

        if ("REJECT".equals(action) || "DECLINE".equals(action)) {
            jr.setStatus(JoinRequestStatus.REJECTED);
            jr.setReviewedBy(reviewer);
            jr.setReviewedAt(now);
            joinRequestRepository.saveAndFlush(jr);

            // Never record rejected applicant details in general household activity feed!
            eventPublisher.publishEvent(NotificationEvent.builder()
                    .recipientId(jr.getApplicant().getId())
                    .type(NotificationType.HOUSEHOLD_JOIN_REQUEST_REJECTED)
                    .category(NotificationCategory.HOUSEHOLD)
                    .priority(NotificationPriority.NORMAL)
                    .title("Join request declined")
                    .message("Your request to join " + household.getName() + " was declined.")
                    .referenceType(HouseholdConstants.REF_HOUSEHOLD)
                    .referenceId(householdId)
                    .deduplicationKey("hh_jr_rej:" + jr.getId())
                    .build());
            return toDTO(jr, null, null, false);
        }

        if (!"APPROVE".equals(action) && !"ACCEPT".equals(action)) {
            throw new BadRequestException("INVALID_ACTION", "Action must be APPROVE or REJECT.");
        }

        // Strict transactional revalidation before accepting
        if (household.getStatus() != HouseholdStatus.ACTIVE) {
            throw new BadRequestException("HOUSEHOLD_ARCHIVED", "Archived households cannot accept new members.");
        }
        User applicant = userRepository.findByIdForUpdate(jr.getApplicant().getId())
                .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "Applicant not found."));
        if (memberRepository.existsByUserIdAndMembershipStatus(applicant.getId(), MembershipStatus.ACTIVE)) {
            throw new ConflictException("APPLICANT_ALREADY_IN_HOUSEHOLD",
                    "This applicant already joined another active household.");
        }
        if (userBlockRepository.isBlockedEitherDirection(adminId, applicant.getId())) {
            throw new ForbiddenException("USER_BLOCKED", "Cannot approve a blocked user.");
        }
        long activeCount = memberRepository.countByHouseholdIdAndMembershipStatus(householdId, MembershipStatus.ACTIVE);
        if (activeCount >= household.getMaximumMembers()) {
            throw new BadRequestException("HOUSEHOLD_FULL",
                    "This household is already at full capacity (" + activeCount + "/" + household.getMaximumMembers() + ").");
        }

        if (jr.getInvitation() != null) {
            HouseholdInvitation inv = invitationRepository.findByIdForUpdate(jr.getInvitation().getId()).orElse(null);
            if (inv != null) {
                assertInvitationUsable(applicant.getId(), inv);
                inv.setUsedCount(inv.getUsedCount() + 1);
                if (inv.getUsedCount() >= inv.getMaximumUses()) {
                    inv.setStatus(InvitationStatus.USED);
                }
                invitationRepository.saveAndFlush(inv);
            }
        }

        memberRepository.saveAndFlush(HouseholdMember.builder()
                .household(household)
                .user(applicant)
                .role(HouseholdRole.MEMBER)
                .membershipStatus(MembershipStatus.ACTIVE)
                .joinedAt(now)
                .build());

        jr.setStatus(JoinRequestStatus.APPROVED);
        jr.setReviewedBy(reviewer);
        jr.setReviewedAt(now);
        joinRequestRepository.saveAndFlush(jr);

        // Cancel applicant's other pending household requests
        joinRequestRepository.cancelOtherPendingForApplicant(applicant.getId(), jr.getId(), now);

        activityService.record(householdId, applicant.getId(), HouseholdActivityType.MEMBER_JOINED,
                jr.getId(), Map.of("memberName", applicant.getFullName()));

        eventPublisher.publishEvent(NotificationEvent.builder()
                .recipientId(applicant.getId())
                .actorId(adminId)
                .type(NotificationType.HOUSEHOLD_JOIN_REQUEST_APPROVED)
                .category(NotificationCategory.HOUSEHOLD)
                .priority(NotificationPriority.HIGH)
                .title("Welcome to " + household.getName())
                .message("Your request to join " + household.getName() + " was approved.")
                .referenceType(HouseholdConstants.REF_HOUSEHOLD)
                .referenceId(householdId)
                .deduplicationKey("hh_jr_app:" + jr.getId())
                .build());

        for (HouseholdMember m : memberRepository.findActiveByHouseholdIdWithUser(householdId)) {
            UUID uid = m.getUser().getId();
            if (!uid.equals(applicant.getId()) && !uid.equals(adminId)) {
                eventPublisher.publishEvent(NotificationEvent.builder()
                        .recipientId(uid)
                        .actorId(applicant.getId())
                        .type(NotificationType.HOUSEHOLD_MEMBER_JOINED)
                        .category(NotificationCategory.HOUSEHOLD)
                        .priority(NotificationPriority.NORMAL)
                        .title("New flatmate joined")
                        .message(applicant.getFullName() + " joined " + household.getName() + ".")
                        .referenceType(HouseholdConstants.REF_HOUSEHOLD)
                        .referenceId(householdId)
                        .deduplicationKey("hh_joined:" + jr.getId() + ":" + uid)
                        .build());
            }
        }

        return toDTO(jr, null, null, false);
    }

    @Override
    @Transactional
    public void cancelRequest(UUID applicantId, UUID requestId) {
        HouseholdJoinRequest jr = joinRequestRepository.findByIdForUpdate(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("REQUEST_NOT_FOUND", "Join request not found."));
        if (!jr.getApplicant().getId().equals(applicantId)) {
            throw new ForbiddenException("FORBIDDEN", "Only the applicant can cancel this request.");
        }
        if (jr.getStatus() != JoinRequestStatus.PENDING) {
            throw new ConflictException("INVALID_STATE", "This request can no longer be cancelled.");
        }
        jr.setStatus(JoinRequestStatus.CANCELLED);
        jr.setUpdatedAt(Instant.now());
        joinRequestRepository.saveAndFlush(jr);
    }

    private void assertInvitationUsable(UUID applicantId, HouseholdInvitation inv) {
        if (inv.getStatus() == InvitationStatus.REVOKED) {
            throw new BadRequestException("INVITATION_REVOKED", "This invitation has been revoked.");
        }
        if (inv.getStatus() == InvitationStatus.USED || inv.getUsedCount() >= inv.getMaximumUses()) {
            throw new BadRequestException("INVITATION_USED", "This invitation has already been used.");
        }
        if (inv.getStatus() == InvitationStatus.EXPIRED || Instant.now().isAfter(inv.getExpiresAt())) {
            throw new BadRequestException("INVITATION_EXPIRED", "This invitation has expired.");
        }
        if (inv.getInvitedUser() != null && !inv.getInvitedUser().getId().equals(applicantId)) {
            throw new ForbiddenException("INVITATION_RESTRICTED", "This invitation was issued for another user.");
        }
    }

    private HouseholdJoinRequestResponseDTO toDTO(
            HouseholdJoinRequest r, UserProfile p, UUID profileId, boolean includeCompat) {
        Household h = r.getHousehold();
        return HouseholdJoinRequestResponseDTO.builder()
                .id(r.getId())
                .householdId(h.getId())
                .householdName(h.getName())
                .city(h.getCity())
                .locality(h.getLocality())
                .applicantId(r.getApplicant().getId())
                .applicantProfileId(profileId)
                .applicantName(r.getApplicant().getFullName())
                .applicantAvatarUrl(p != null && p.getProfileImageKey() != null
                        ? "/api/v1/files/avatars/" + p.getProfileImageKey() : null)
                .applicantOccupation(p != null && p.getOccupation() != null ? p.getOccupation().name() : null)
                .message(r.getMessage())
                .status(r.getStatus())
                .compatibility(includeCompat
                        ? groupCompatibilityService.computeForCandidate(h.getId(), r.getApplicant().getId()) : null)
                .createdAt(r.getCreatedAt())
                .reviewedAt(r.getReviewedAt())
                .build();
    }
}
