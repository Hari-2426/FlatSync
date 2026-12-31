package com.flatsync.household.serviceimpl;

import com.flatsync.authentication.exception.TooManyRequestsException;
import com.flatsync.exception.BadRequestException;
import com.flatsync.exception.ForbiddenException;
import com.flatsync.exception.ResourceNotFoundException;
import com.flatsync.flatmate.entity.FlatmateDiscoveryProfile;
import com.flatsync.flatmate.repository.FlatmateDiscoveryProfileRepository;
import com.flatsync.groupcompatibility.service.GroupCompatibilityService;
import com.flatsync.household.constants.HouseholdConstants;
import com.flatsync.household.entity.Household;
import com.flatsync.household.entity.HouseholdInvitation;
import com.flatsync.household.enums.HouseholdRole;
import com.flatsync.household.enums.HouseholdStatus;
import com.flatsync.household.enums.InvitationStatus;
import com.flatsync.household.enums.MembershipStatus;
import com.flatsync.household.exception.HouseholdNotFoundException;
import com.flatsync.household.repository.HouseholdInvitationRepository;
import com.flatsync.household.repository.HouseholdMemberRepository;
import com.flatsync.household.repository.HouseholdRepository;
import com.flatsync.household.repository.HouseholdRuleRepository;
import com.flatsync.household.requestdtos.CreateInvitationRequestDTO;
import com.flatsync.household.responsedtos.HouseholdInvitationResponseDTO;
import com.flatsync.household.responsedtos.HouseholdRuleResponseDTO;
import com.flatsync.household.service.HouseholdInvitationService;
import com.flatsync.household.service.HouseholdRuleService;
import com.flatsync.household.validator.HouseholdValidator;
import com.flatsync.moderation.repository.UserBlockRepository;
import com.flatsync.notification.enums.NotificationCategory;
import com.flatsync.notification.enums.NotificationPriority;
import com.flatsync.notification.enums.NotificationType;
import com.flatsync.notification.event.NotificationEvent;
import com.flatsync.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class HouseholdInvitationServiceImpl implements HouseholdInvitationService {

    private static final long TEN_MIN_MS = 600_000L;

    private final HouseholdInvitationRepository invitationRepository;
    private final HouseholdRepository householdRepository;
    private final HouseholdMemberRepository memberRepository;
    private final HouseholdRuleRepository ruleRepository;
    private final FlatmateDiscoveryProfileRepository discoveryProfileRepository;
    private final UserBlockRepository userBlockRepository;
    private final HouseholdRuleService ruleService;
    private final GroupCompatibilityService groupCompatibilityService;
    private final HouseholdValidator validator;
    private final ApplicationEventPublisher eventPublisher;

    @Value("${app.frontend.base-url:http://localhost:5173}")
    private String frontendBaseUrl;

    private final Map<UUID, Deque<Long>> failedAttempts = new ConcurrentHashMap<>();

    @Override
    @Transactional
    public HouseholdInvitationResponseDTO createInvitation(UUID adminId, UUID householdId, CreateInvitationRequestDTO request) {
        Household household = householdRepository.findByIdForUpdate(householdId)
                .orElseThrow(() -> new HouseholdNotFoundException("Household not found."));
        if (household.getStatus() != HouseholdStatus.ACTIVE) {
            throw new BadRequestException("HOUSEHOLD_ARCHIVED", "Archived households cannot create invitations.");
        }
        var adminMember = memberRepository
                .findByHouseholdIdAndUserIdAndMembershipStatus(householdId, adminId, MembershipStatus.ACTIVE)
                .filter(m -> m.getRole() == HouseholdRole.ADMIN)
                .orElseThrow(() -> new ForbiddenException("ADMIN_REQUIRED", "Only the household admin can create invitations."));

        User invitedUser = null;
        if (request != null && request.getInvitedProfileId() != null) {
            FlatmateDiscoveryProfile fdp = discoveryProfileRepository.findByIdWithUser(request.getInvitedProfileId())
                    .orElseThrow(() -> new ResourceNotFoundException("PROFILE_NOT_FOUND", "Flatmate profile not found."));
            invitedUser = fdp.getUser();
            if (invitedUser.getId().equals(adminId)) {
                throw new BadRequestException("INVALID_INVITEE", "You are already a member of this household.");
            }
            if (userBlockRepository.isBlockedEitherDirection(adminId, invitedUser.getId())) {
                throw new ForbiddenException("USER_BLOCKED", "You cannot invite this user.");
            }
            if (memberRepository.existsByUserIdAndMembershipStatus(invitedUser.getId(), MembershipStatus.ACTIVE)) {
                throw new BadRequestException("ALREADY_IN_HOUSEHOLD", "This user already belongs to an active household.");
            }
        }

        String rawToken = validator.generateSecureToken();
        String rawCode = validator.generateReadableCode();
        String normCode = validator.normalizeCode(rawCode);
        int maxUses = (request != null && request.getMaximumUses() != null && invitedUser == null)
                ? request.getMaximumUses() : 1;

        HouseholdInvitation inv = invitationRepository.saveAndFlush(HouseholdInvitation.builder()
                .household(household)
                .createdBy(adminMember.getUser())
                .invitedUser(invitedUser)
                .invitationTokenHash(validator.hashSecret(rawToken))
                .invitationCodeHash(validator.hashSecret(normCode))
                .expiresAt(Instant.now().plus(Duration.ofHours(HouseholdConstants.INVITATION_VALIDITY_HOURS)))
                .status(InvitationStatus.ACTIVE)
                .maximumUses(maxUses)
                .usedCount(0)
                .build());

        if (invitedUser != null) {
            eventPublisher.publishEvent(NotificationEvent.builder()
                    .recipientId(invitedUser.getId())
                    .actorId(adminId)
                    .type(NotificationType.HOUSEHOLD_INVITATION_RECEIVED)
                    .category(NotificationCategory.HOUSEHOLD)
                    .priority(NotificationPriority.HIGH)
                    .title("Household invitation")
                    .message(adminMember.getUser().getFullName() + " invited you to join " + household.getName() + ".")
                    .referenceType(HouseholdConstants.REF_HOUSEHOLD_INVITATION)
                    .referenceId(inv.getId())
                    .deduplicationKey("hh_inv:" + inv.getId())
                    .build());
        }

        int active = (int) memberRepository.countByHouseholdIdAndMembershipStatus(householdId, MembershipStatus.ACTIVE);
        return HouseholdInvitationResponseDTO.builder()
                .id(inv.getId())
                .householdId(householdId)
                .householdName(household.getName())
                .city(household.getCity())
                .locality(household.getLocality())
                .bhkConfiguration(household.getBhkConfiguration())
                .activeMembers(active)
                .maximumMembers(household.getMaximumMembers())
                .availableSpaces(Math.max(0, household.getMaximumMembers() - active))
                .invitedByName(adminMember.getUser().getFullName())
                .invitedUserName(invitedUser != null ? invitedUser.getFullName() : null)
                .status(inv.getStatus())
                .maximumUses(inv.getMaximumUses())
                .usedCount(inv.getUsedCount())
                .expiresAt(inv.getExpiresAt())
                .createdAt(inv.getCreatedAt())
                .invitationCode(rawCode)
                .invitationToken(rawToken)
                .invitationLink(frontendBaseUrl.replaceAll("/+$", "") + "/join-flat?token=" + rawToken)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<HouseholdInvitationResponseDTO> listHouseholdInvitations(UUID adminId, UUID householdId) {
        memberRepository.findByHouseholdIdAndUserIdAndMembershipStatus(householdId, adminId, MembershipStatus.ACTIVE)
                .filter(m -> m.getRole() == HouseholdRole.ADMIN)
                .orElseThrow(() -> new ForbiddenException("ADMIN_REQUIRED", "Only the household admin can view invitations."));
        int active = (int) memberRepository.countByHouseholdIdAndMembershipStatus(householdId, MembershipStatus.ACTIVE);
        return invitationRepository.findAllByHouseholdId(householdId).stream().map(inv -> {
            Household h = inv.getHousehold();
            return HouseholdInvitationResponseDTO.builder()
                    .id(inv.getId())
                    .householdId(householdId)
                    .householdName(h.getName())
                    .activeMembers(active)
                    .maximumMembers(h.getMaximumMembers())
                    .availableSpaces(Math.max(0, h.getMaximumMembers() - active))
                    .invitedUserName(inv.getInvitedUser() != null ? inv.getInvitedUser().getFullName() : null)
                    .status(effectiveStatus(inv))
                    .maximumUses(inv.getMaximumUses())
                    .usedCount(inv.getUsedCount())
                    .expiresAt(inv.getExpiresAt())
                    .createdAt(inv.getCreatedAt())
                    .build();
        }).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<HouseholdInvitationResponseDTO> listMyPendingInvitations(UUID userId) {
        Instant now = Instant.now();
        return invitationRepository.findActiveForInvitedUser(userId).stream()
                .filter(inv -> inv.getHousehold().getStatus() == HouseholdStatus.ACTIVE
                        && now.isBefore(inv.getExpiresAt())
                        && inv.getUsedCount() < inv.getMaximumUses())
                .map(inv -> buildPreview(userId, inv))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public HouseholdInvitationResponseDTO previewByToken(UUID viewerId, String token) {
        checkRateLimit(viewerId);
        if (token == null || token.isBlank()) {
            recordFailure(viewerId);
            throw new BadRequestException("INVALID_INVITATION", "Invalid invitation link.");
        }
        String hash = validator.hashSecret(token.trim());
        HouseholdInvitation inv = invitationRepository.findByTokenHashWithHousehold(hash)
                .orElseThrow(() -> {
                    recordFailure(viewerId);
                    return new ResourceNotFoundException("INVALID_INVITATION", "Invitation not found or invalid.");
                });
        validateUsable(viewerId, inv);
        return buildPreview(viewerId, inv);
    }

    @Override
    @Transactional(readOnly = true)
    public HouseholdInvitationResponseDTO previewByCode(UUID viewerId, String code) {
        checkRateLimit(viewerId);
        String norm = validator.normalizeCode(code);
        if (norm.length() < 6) {
            recordFailure(viewerId);
            throw new BadRequestException("INVALID_INVITATION", "Enter a valid invitation code.");
        }
        String hash = validator.hashSecret(norm);
        HouseholdInvitation inv = invitationRepository.findByCodeHashWithHousehold(hash)
                .orElseThrow(() -> {
                    recordFailure(viewerId);
                    return new ResourceNotFoundException("INVALID_INVITATION", "Invitation code not found or invalid.");
                });
        validateUsable(viewerId, inv);
        return buildPreview(viewerId, inv);
    }

    @Override
    @Transactional
    public void revokeInvitation(UUID adminId, UUID householdId, UUID invitationId) {
        memberRepository.findByHouseholdIdAndUserIdAndMembershipStatus(householdId, adminId, MembershipStatus.ACTIVE)
                .filter(m -> m.getRole() == HouseholdRole.ADMIN)
                .orElseThrow(() -> new ForbiddenException("ADMIN_REQUIRED", "Only the household admin can revoke invitations."));
        HouseholdInvitation inv = invitationRepository.findByIdForUpdate(invitationId)
                .orElseThrow(() -> new ResourceNotFoundException("INVITATION_NOT_FOUND", "Invitation not found."));
        if (!inv.getHousehold().getId().equals(householdId)) {
            throw new ResourceNotFoundException("INVITATION_NOT_FOUND", "Invitation not found.");
        }
        inv.setStatus(InvitationStatus.REVOKED);
        inv.setRevokedAt(Instant.now());
        invitationRepository.saveAndFlush(inv);
    }

    private void validateUsable(UUID viewerId, HouseholdInvitation inv) {
        if (inv.getStatus() == InvitationStatus.REVOKED) {
            throw new BadRequestException("INVITATION_REVOKED", "This invitation has been revoked.");
        }
        if (inv.getStatus() == InvitationStatus.USED || inv.getUsedCount() >= inv.getMaximumUses()) {
            throw new BadRequestException("INVITATION_USED", "This invitation has already been used.");
        }
        if (inv.getStatus() == InvitationStatus.EXPIRED || Instant.now().isAfter(inv.getExpiresAt())) {
            throw new BadRequestException("INVITATION_EXPIRED", "This invitation has expired.");
        }
        if (inv.getHousehold().getStatus() != HouseholdStatus.ACTIVE) {
            throw new BadRequestException("HOUSEHOLD_ARCHIVED", "This household is no longer accepting members.");
        }
        if (inv.getInvitedUser() != null && !inv.getInvitedUser().getId().equals(viewerId)) {
            throw new ForbiddenException("INVITATION_RESTRICTED", "This invitation was issued for another user.");
        }
    }

    private HouseholdInvitationResponseDTO buildPreview(UUID viewerId, HouseholdInvitation inv) {
        Household h = inv.getHousehold();
        int active = (int) memberRepository.countByHouseholdIdAndMembershipStatus(h.getId(), MembershipStatus.ACTIVE);
        List<HouseholdRuleResponseDTO> rules = ruleRepository
                .findAllByHouseholdIdOrderByRuleTypeAscCreatedAtAsc(h.getId())
                .stream()
                .map(r -> HouseholdRuleResponseDTO.builder()
                        .id(r.getId())
                        .ruleType(r.getRuleType())
                        .ruleValue(r.getRuleValue())
                        .description(r.getDescription())
                        .updatedAt(r.getUpdatedAt())
                        .build())
                .toList();
        return HouseholdInvitationResponseDTO.builder()
                .id(inv.getId())
                .householdId(h.getId())
                .householdName(h.getName())
                .city(h.getCity())
                .locality(h.getLocality())
                .bhkConfiguration(h.getBhkConfiguration())
                .activeMembers(active)
                .maximumMembers(h.getMaximumMembers())
                .availableSpaces(Math.max(0, h.getMaximumMembers() - active))
                .invitedByName(inv.getCreatedBy() != null ? inv.getCreatedBy().getFullName() : null)
                .status(effectiveStatus(inv))
                .expiresAt(inv.getExpiresAt())
                .rules(rules)
                .compatibility(groupCompatibilityService.computeForCandidate(h.getId(), viewerId))
                .build();
    }

    private InvitationStatus effectiveStatus(HouseholdInvitation inv) {
        if (inv.getStatus() == InvitationStatus.ACTIVE && Instant.now().isAfter(inv.getExpiresAt())) {
            return InvitationStatus.EXPIRED;
        }
        return inv.getStatus();
    }

    private void checkRateLimit(UUID userId) {
        long now = System.currentTimeMillis();
        Deque<Long> q = failedAttempts.computeIfAbsent(userId, k -> new ArrayDeque<>());
        synchronized (q) {
            while (!q.isEmpty() && now - q.peekFirst() > TEN_MIN_MS) q.pollFirst();
            if (q.size() >= HouseholdConstants.MAX_FAILED_INVITE_ATTEMPTS_PER_10_MIN) {
                throw new TooManyRequestsException("RATE_LIMITED", "Too many invalid invitation attempts. Please try again later.");
            }
        }
    }

    private void recordFailure(UUID userId) {
        Deque<Long> q = failedAttempts.computeIfAbsent(userId, k -> new ArrayDeque<>());
        synchronized (q) {
            q.addLast(System.currentTimeMillis());
        }
    }
}
