package com.flatsync.household.serviceimpl;

import com.flatsync.authentication.exception.ConflictException;
import com.flatsync.balance.service.BalanceService;
import com.flatsync.exception.BadRequestException;
import com.flatsync.exception.ForbiddenException;
import com.flatsync.exception.ResourceNotFoundException;
import com.flatsync.flatmate.entity.FlatmateDiscoveryProfile;
import com.flatsync.flatmate.repository.FlatmateDiscoveryProfileRepository;
import com.flatsync.household.constants.HouseholdConstants;
import com.flatsync.household.entity.Household;
import com.flatsync.household.entity.HouseholdAdminTransfer;
import com.flatsync.household.entity.HouseholdMember;
import com.flatsync.household.enums.AdminTransferStatus;
import com.flatsync.household.enums.HouseholdActivityType;
import com.flatsync.household.enums.HouseholdRole;
import com.flatsync.household.enums.InvitationStatus;
import com.flatsync.household.enums.MembershipStatus;
import com.flatsync.household.event.HouseholdMemberDepartedEvent;
import com.flatsync.household.exception.HouseholdNotFoundException;
import com.flatsync.household.repository.HouseholdAdminTransferRepository;
import com.flatsync.household.repository.HouseholdInvitationRepository;
import com.flatsync.household.repository.HouseholdMemberRepository;
import com.flatsync.household.repository.HouseholdRepository;
import com.flatsync.household.requestdtos.TransferAdminRequestDTO;
import com.flatsync.household.responsedtos.AdminTransferResponseDTO;
import com.flatsync.household.responsedtos.HouseholdMemberResponseDTO;
import com.flatsync.household.service.HouseholdActivityService;
import com.flatsync.household.service.HouseholdMemberService;
import com.flatsync.notification.enums.NotificationCategory;
import com.flatsync.notification.enums.NotificationPriority;
import com.flatsync.notification.enums.NotificationType;
import com.flatsync.notification.event.NotificationEvent;
import com.flatsync.profile.entity.UserProfile;
import com.flatsync.profile.repository.UserProfileRepository;
import com.flatsync.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class HouseholdMemberServiceImpl implements HouseholdMemberService {

    private final HouseholdRepository householdRepository;
    private final HouseholdMemberRepository memberRepository;
    private final HouseholdInvitationRepository invitationRepository;
    private final HouseholdAdminTransferRepository transferRepository;
    private final UserProfileRepository userProfileRepository;
    private final FlatmateDiscoveryProfileRepository discoveryProfileRepository;
    private final HouseholdActivityService activityService;
    private final BalanceService balanceService;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    @Transactional(readOnly = true)
    public List<HouseholdMemberResponseDTO> getMembers(UUID userId, UUID householdId) {
        memberRepository.findByHouseholdIdAndUserIdAndMembershipStatus(householdId, userId, MembershipStatus.ACTIVE)
                .orElseThrow(() -> new ForbiddenException("NOT_HOUSEHOLD_MEMBER", "You do not have access to this household."));
        List<HouseholdMember> members = memberRepository.findActiveByHouseholdIdWithUser(householdId);
        List<UUID> uids = members.stream().map(m -> m.getUser().getId()).toList();
        Map<UUID, UserProfile> pMap = new HashMap<>();
        Map<UUID, UUID> fdpMap = new HashMap<>();
        if (!uids.isEmpty()) {
            userProfileRepository.findAllByUserIdInWithUser(uids).forEach(p -> pMap.put(p.getUser().getId(), p));
            discoveryProfileRepository.findAllByUserIdInWithUser(uids).forEach(f -> fdpMap.put(f.getUser().getId(), f.getId()));
        }
        return members.stream().map(m -> {
            User u = m.getUser();
            UserProfile p = pMap.get(u.getId());
            return HouseholdMemberResponseDTO.builder()
                    .id(m.getId())
                    .userId(u.getId())
                    .profileId(fdpMap.get(u.getId()))
                    .displayName(u.getFullName())
                    .avatarUrl(p != null && p.getProfileImageKey() != null ? "/api/v1/files/avatars/" + p.getProfileImageKey() : null)
                    .occupation(p != null && p.getOccupation() != null ? p.getOccupation().name() : null)
                    .role(m.getRole())
                    .status(m.getMembershipStatus())
                    .emailVerified(u.isEmailVerified())
                    .self(u.getId().equals(userId))
                    .joinedAt(m.getJoinedAt())
                    .build();
        }).toList();
    }

    @Override
    @Transactional
    public void removeMember(UUID adminId, UUID householdId, UUID targetUserId) {
        Household household = householdRepository.findByIdForUpdate(householdId)
                .orElseThrow(() -> new HouseholdNotFoundException("Household not found."));
        HouseholdMember admin = memberRepository
                .findByHouseholdIdAndUserIdAndMembershipStatus(householdId, adminId, MembershipStatus.ACTIVE)
                .filter(m -> m.getRole() == HouseholdRole.ADMIN)
                .orElseThrow(() -> new ForbiddenException("ADMIN_REQUIRED", "Only the household admin can remove members."));

        if (adminId.equals(targetUserId)) {
            throw new BadRequestException("CANNOT_REMOVE_SELF", "Use leave or archive instead of removing yourself.");
        }
        HouseholdMember target = memberRepository
                .findByHouseholdIdAndUserIdAndMembershipStatus(householdId, targetUserId, MembershipStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("MEMBER_NOT_FOUND", "Active member not found."));

        // Prevent erasing debts via normal admin removal
        balanceService.assertMemberCanLeaveHousehold(householdId, targetUserId);

        target.setMembershipStatus(MembershipStatus.REMOVED);
        target.setLeftAt(Instant.now());
        memberRepository.saveAndFlush(target);

        eventPublisher.publishEvent(new HouseholdMemberDepartedEvent(
                householdId, target.getId(), targetUserId, adminId, true));

        activityService.record(householdId, adminId, HouseholdActivityType.MEMBER_REMOVED,
                targetUserId, Map.of("memberName", target.getUser().getFullName()));

        eventPublisher.publishEvent(NotificationEvent.builder()
                .recipientId(targetUserId)
                .actorId(adminId)
                .type(NotificationType.HOUSEHOLD_MEMBER_REMOVED)
                .category(NotificationCategory.HOUSEHOLD)
                .priority(NotificationPriority.HIGH)
                .title("Removed from household")
                .message("You were removed from " + household.getName() + ".")
                .referenceType(HouseholdConstants.REF_HOUSEHOLD)
                .referenceId(householdId)
                .deduplicationKey("hh_rem:" + target.getId())
                .build());
    }

    @Override
    @Transactional
    public void leaveHousehold(UUID userId, UUID householdId) {
        Household household = householdRepository.findByIdForUpdate(householdId)
                .orElseThrow(() -> new HouseholdNotFoundException("Household not found."));
        HouseholdMember me = memberRepository
                .findByHouseholdIdAndUserIdAndMembershipStatus(householdId, userId, MembershipStatus.ACTIVE)
                .orElseThrow(() -> new ForbiddenException("NOT_HOUSEHOLD_MEMBER", "You are not an active member of this household."));

        // Validate unsettled financial balances, pending settlements, payer approvals & corrections BEFORE leaving
        balanceService.assertMemberCanLeaveHousehold(householdId, userId);

        long activeCount = memberRepository.countByHouseholdIdAndMembershipStatus(householdId, MembershipStatus.ACTIVE);
        if (me.getRole() == HouseholdRole.ADMIN) {
            if (activeCount > 1) {
                throw new BadRequestException("ADMIN_TRANSFER_REQUIRED",
                        "Transfer administration to another member before leaving this flat.");
            }
            throw new BadRequestException("ARCHIVE_REQUIRED",
                    "As the only remaining member, archive this household to leave.");
        }

        me.setMembershipStatus(MembershipStatus.LEFT);
        me.setLeftAt(Instant.now());
        memberRepository.saveAndFlush(me);

        eventPublisher.publishEvent(new HouseholdMemberDepartedEvent(
                householdId, me.getId(), userId, userId, false));

        activityService.record(householdId, userId, HouseholdActivityType.MEMBER_LEFT,
                userId, Map.of("memberName", me.getUser().getFullName()));

        memberRepository.findByHouseholdIdAndRoleAndMembershipStatus(householdId, HouseholdRole.ADMIN, MembershipStatus.ACTIVE)
                .ifPresent(admin -> eventPublisher.publishEvent(NotificationEvent.builder()
                        .recipientId(admin.getUser().getId())
                        .actorId(userId)
                        .type(NotificationType.HOUSEHOLD_MEMBER_LEFT)
                        .category(NotificationCategory.HOUSEHOLD)
                        .priority(NotificationPriority.NORMAL)
                        .title("Member left household")
                        .message(me.getUser().getFullName() + " left " + household.getName() + ".")
                        .referenceType(HouseholdConstants.REF_HOUSEHOLD)
                        .referenceId(householdId)
                        .deduplicationKey("hh_left:" + me.getId())
                        .build()));
    }

    @Override
    @Transactional
    public AdminTransferResponseDTO requestAdminTransfer(UUID adminId, UUID householdId, TransferAdminRequestDTO request) {
        Household household = householdRepository.findByIdForUpdate(householdId)
                .orElseThrow(() -> new HouseholdNotFoundException("Household not found."));
        HouseholdMember admin = memberRepository
                .findByHouseholdIdAndUserIdAndMembershipStatus(householdId, adminId, MembershipStatus.ACTIVE)
                .filter(m -> m.getRole() == HouseholdRole.ADMIN)
                .orElseThrow(() -> new ForbiddenException("ADMIN_REQUIRED", "Only the current admin can transfer ownership."));

        if (adminId.equals(request.getTargetUserId())) {
            throw new BadRequestException("INVALID_TARGET", "Select another active household member.");
        }
        HouseholdMember target = memberRepository
                .findByHouseholdIdAndUserIdAndMembershipStatus(householdId, request.getTargetUserId(), MembershipStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("MEMBER_NOT_FOUND", "Target member is not active in this household."));

        transferRepository.findPendingByHouseholdId(householdId).ifPresent(existing -> {
            throw new ConflictException("TRANSFER_ALREADY_PENDING",
                    "An admin transfer request is already pending. Cancel it first.");
        });

        HouseholdAdminTransfer transfer = transferRepository.saveAndFlush(HouseholdAdminTransfer.builder()
                .household(household)
                .fromAdmin(admin.getUser())
                .toMember(target.getUser())
                .status(AdminTransferStatus.PENDING)
                .expiresAt(Instant.now().plus(Duration.ofHours(HouseholdConstants.ADMIN_TRANSFER_VALIDITY_HOURS)))
                .build());

        activityService.record(householdId, adminId, HouseholdActivityType.ADMIN_TRANSFER_REQUESTED,
                transfer.getId(), Map.of("memberName", target.getUser().getFullName()));

        eventPublisher.publishEvent(NotificationEvent.builder()
                .recipientId(target.getUser().getId())
                .actorId(adminId)
                .type(NotificationType.HOUSEHOLD_ADMIN_TRANSFER_REQUESTED)
                .category(NotificationCategory.HOUSEHOLD)
                .priority(NotificationPriority.HIGH)
                .title("Admin transfer request")
                .message(admin.getUser().getFullName() + " asked to transfer admin ownership of " + household.getName() + " to you.")
                .referenceType(HouseholdConstants.REF_HOUSEHOLD)
                .referenceId(householdId)
                .deduplicationKey("hh_xfer_req:" + transfer.getId())
                .build());

        return toTransferDTO(transfer);
    }

    @Override
    @Transactional
    public AdminTransferResponseDTO respondToAdminTransfer(UUID userId, UUID transferId, String action) {
        HouseholdAdminTransfer transfer = transferRepository.findByIdForUpdate(transferId)
                .orElseThrow(() -> new ResourceNotFoundException("TRANSFER_NOT_FOUND", "Admin transfer request not found."));
        if (!transfer.getToMember().getId().equals(userId)) {
            throw new ForbiddenException("FORBIDDEN", "Only the nominated member can respond to this request.");
        }
        if (transfer.getStatus() != AdminTransferStatus.PENDING) {
            throw new ConflictException("INVALID_STATE", "This transfer request is no longer pending.");
        }
        Instant now = Instant.now();
        if (now.isAfter(transfer.getExpiresAt())) {
            transfer.setStatus(AdminTransferStatus.EXPIRED);
            transfer.setRespondedAt(now);
            transferRepository.saveAndFlush(transfer);
            throw new BadRequestException("TRANSFER_EXPIRED", "This admin transfer request has expired.");
        }

        String norm = action == null ? "" : action.trim().toUpperCase();
        if ("DECLINE".equals(norm)) {
            transfer.setStatus(AdminTransferStatus.DECLINED);
            transfer.setRespondedAt(now);
            return toTransferDTO(transferRepository.saveAndFlush(transfer));
        }
        if (!"ACCEPT".equals(norm)) {
            throw new BadRequestException("INVALID_ACTION", "Action must be ACCEPT or DECLINE.");
        }

        Household household = householdRepository.findByIdForUpdate(transfer.getHousehold().getId())
                .orElseThrow(() -> new HouseholdNotFoundException("Household not found."));
        HouseholdMember currentAdmin = memberRepository
                .findByHouseholdIdAndUserIdAndMembershipStatus(household.getId(), transfer.getFromAdmin().getId(), MembershipStatus.ACTIVE)
                .filter(m -> m.getRole() == HouseholdRole.ADMIN)
                .orElseThrow(() -> new ConflictException("INVALID_STATE", "Previous admin is no longer active."));
        HouseholdMember newAdmin = memberRepository
                .findByHouseholdIdAndUserIdAndMembershipStatus(household.getId(), userId, MembershipStatus.ACTIVE)
                .orElseThrow(() -> new ConflictException("INVALID_STATE", "You are no longer an active member."));

        // Demote old admin BEFORE promoting new admin to honor uq_hm_active_admin at every instant
        currentAdmin.setRole(HouseholdRole.MEMBER);
        memberRepository.saveAndFlush(currentAdmin);
        newAdmin.setRole(HouseholdRole.ADMIN);
        memberRepository.saveAndFlush(newAdmin);

        // Revoke outstanding invitations created by the previous admin
        invitationRepository.findByHouseholdIdAndStatus(household.getId(), InvitationStatus.ACTIVE).forEach(inv -> {
            inv.setStatus(InvitationStatus.REVOKED);
            inv.setRevokedAt(now);
            invitationRepository.save(inv);
        });

        transfer.setStatus(AdminTransferStatus.ACCEPTED);
        transfer.setRespondedAt(now);
        transferRepository.saveAndFlush(transfer);

        activityService.record(household.getId(), userId, HouseholdActivityType.ADMIN_TRANSFERRED,
                transfer.getId(), Map.of("memberName", newAdmin.getUser().getFullName()));

        eventPublisher.publishEvent(NotificationEvent.builder()
                .recipientId(currentAdmin.getUser().getId())
                .actorId(userId)
                .type(NotificationType.HOUSEHOLD_ADMIN_TRANSFERRED)
                .category(NotificationCategory.HOUSEHOLD)
                .priority(NotificationPriority.HIGH)
                .title("Admin ownership transferred")
                .message(newAdmin.getUser().getFullName() + " is now the admin of " + household.getName() + ".")
                .referenceType(HouseholdConstants.REF_HOUSEHOLD)
                .referenceId(household.getId())
                .deduplicationKey("hh_xfer_done:" + transfer.getId())
                .build());

        return toTransferDTO(transfer);
    }

    @Override
    @Transactional
    public void cancelAdminTransfer(UUID adminId, UUID transferId) {
        HouseholdAdminTransfer transfer = transferRepository.findByIdForUpdate(transferId)
                .orElseThrow(() -> new ResourceNotFoundException("TRANSFER_NOT_FOUND", "Transfer request not found."));
        if (!transfer.getFromAdmin().getId().equals(adminId)) {
            throw new ForbiddenException("FORBIDDEN", "Only the requesting admin can cancel this transfer.");
        }
        if (transfer.getStatus() != AdminTransferStatus.PENDING) {
            throw new ConflictException("INVALID_STATE", "Transfer request is no longer pending.");
        }
        transfer.setStatus(AdminTransferStatus.CANCELLED);
        transfer.setRespondedAt(Instant.now());
        transferRepository.saveAndFlush(transfer);
    }

    @Override
    @Transactional(readOnly = true)
    public AdminTransferResponseDTO getPendingTransferForUser(UUID userId) {
        return transferRepository.findFirstByToMemberIdAndStatus(userId, AdminTransferStatus.PENDING)
                .map(this::toTransferDTO)
                .orElse(null);
    }

    private AdminTransferResponseDTO toTransferDTO(HouseholdAdminTransfer t) {
        return AdminTransferResponseDTO.builder()
                .id(t.getId())
                .householdId(t.getHousehold().getId())
                .householdName(t.getHousehold().getName())
                .fromAdminId(t.getFromAdmin().getId())
                .fromAdminName(t.getFromAdmin().getFullName())
                .toMemberId(t.getToMember().getId())
                .toMemberName(t.getToMember().getFullName())
                .status(t.getStatus())
                .expiresAt(t.getExpiresAt())
                .createdAt(t.getCreatedAt())
                .build();
    }
}
