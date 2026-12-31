package com.flatsync.settlement.serviceimpl;

import com.flatsync.authentication.exception.ConflictException;
import com.flatsync.balance.enums.LedgerEntryType;
import com.flatsync.balance.enums.LedgerSourceType;
import com.flatsync.balance.service.BalanceService;
import com.flatsync.balance.service.LedgerService;
import com.flatsync.exception.BadRequestException;
import com.flatsync.exception.ForbiddenException;
import com.flatsync.exception.ResourceNotFoundException;
import com.flatsync.expense.constants.ExpenseConstants;
import com.flatsync.expense.service.ExpenseRealtimeService;
import com.flatsync.expense.validator.ExpenseValidator;
import com.flatsync.household.entity.Household;
import com.flatsync.household.entity.HouseholdMember;
import com.flatsync.household.enums.MembershipStatus;
import com.flatsync.household.repository.HouseholdMemberRepository;
import com.flatsync.household.repository.HouseholdRepository;
import com.flatsync.notification.enums.NotificationCategory;
import com.flatsync.notification.enums.NotificationPriority;
import com.flatsync.notification.enums.NotificationType;
import com.flatsync.notification.event.NotificationEvent;
import com.flatsync.profile.entity.UserProfile;
import com.flatsync.profile.repository.UserProfileRepository;
import com.flatsync.settlement.constants.SettlementConstants;
import com.flatsync.settlement.entity.Settlement;
import com.flatsync.settlement.entity.SettlementActivity;
import com.flatsync.settlement.enums.SettlementActivityType;
import com.flatsync.settlement.enums.SettlementCorrectionStatus;
import com.flatsync.settlement.enums.SettlementStatus;
import com.flatsync.settlement.exception.SettlementNotFoundException;
import com.flatsync.settlement.repository.SettlementActivityRepository;
import com.flatsync.settlement.repository.SettlementCorrectionRepository;
import com.flatsync.settlement.repository.SettlementRepository;
import com.flatsync.settlement.requestdtos.CreateSettlementRequestDTO;
import com.flatsync.settlement.responsedtos.SettlementActivityResponseDTO;
import com.flatsync.settlement.responsedtos.SettlementHistoryResponseDTO;
import com.flatsync.settlement.responsedtos.SettlementResponseDTO;
import com.flatsync.settlement.service.SettlementService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SettlementServiceImpl implements SettlementService {

    private final HouseholdRepository householdRepository;
    private final HouseholdMemberRepository memberRepository;
    private final SettlementRepository settlementRepository;
    private final SettlementActivityRepository activityRepository;
    private final SettlementCorrectionRepository correctionRepository;
    private final BalanceService balanceService;
    private final LedgerService ledgerService;
    private final ExpenseRealtimeService realtimeService;
    private final ExpenseValidator validator;
    private final UserProfileRepository userProfileRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    @Override
    @Transactional
    public SettlementResponseDTO createSettlement(UUID userId, CreateSettlementRequestDTO request) {
        HouseholdMember senderMember = memberRepository.findActiveByUserId(userId)
                .orElseThrow(() -> new BadRequestException("NO_ACTIVE_HOUSEHOLD", "Create or join a household first."));
        UUID hid = senderMember.getHousehold().getId();
        Household household = householdRepository.findByIdForUpdate(hid)
                .orElseThrow(() -> new BadRequestException("HOUSEHOLD_NOT_FOUND", "Household not found."));

        if (userId.equals(request.getReceiverUserId())) {
            throw new BadRequestException("SELF_SETTLEMENT", "You cannot record a settlement to yourself.");
        }
        validator.validatePositiveAmount(request.getAmount(), "Settlement amount");
        BigDecimal amount = request.getAmount().setScale(2, RoundingMode.HALF_UP);
        LocalDate payDate = request.getPaymentDate() != null
                ? request.getPaymentDate()
                : clock.instant().atZone(ZoneId.of(ExpenseConstants.DEFAULT_TIMEZONE)).toLocalDate();
        String note = validator.cleanOptional(request.getNote(), 500);
        String idemKey = validator.cleanOptional(request.getIdempotencyKey(), 120);
        String hash = validator.sha256(request.getReceiverUserId() + "|" + amount + "|" + request.getPaymentMethod() + "|" + payDate);

        if (idemKey != null) {
            Optional<Settlement> dup = settlementRepository.findByHouseholdIdAndSenderIdAndIdempotencyKey(hid, userId, idemKey);
            if (dup.isPresent()) {
                Settlement s = dup.get();
                if (!hash.equals(s.getPayloadHash())) {
                    throw new ConflictException("IDEMPOTENCY_CONFLICT", "Idempotency key already used with different payment details.");
                }
                return toDTO(s, userId, loadAvatars(Set.of(userId, s.getReceiver().getId())));
            }
        }

        HouseholdMember receiverMember = memberRepository
                .findByHouseholdIdAndUserIdAndMembershipStatus(hid, request.getReceiverUserId(), MembershipStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("MEMBER_NOT_FOUND", "Receiver must be an active member of this household."));

        // Validate against sender's actual payable balance minus already pending outgoing reservations
        BigDecimal senderNet = balanceService.getMemberNetBalance(hid, userId);
        if (senderNet.compareTo(BigDecimal.ZERO) >= 0) {
            throw new BadRequestException("NO_PAYABLE_BALANCE", "You do not currently owe money in this household.");
        }
        BigDecimal pendingSent = settlementRepository.sumPendingSentBy(hid, userId);
        BigDecimal availableToPay = senderNet.abs().subtract(pendingSent).max(BigDecimal.ZERO);
        if (amount.compareTo(availableToPay) > 0) {
            throw new BadRequestException("OVERPAYMENT_NOT_ALLOWED",
                    "Amount exceeds your available unpaid balance (" + formatInr(availableToPay) + " after pending confirmations).");
        }

        Settlement s = settlementRepository.saveAndFlush(Settlement.builder()
                .household(household)
                .sender(senderMember.getUser())
                .receiver(receiverMember.getUser())
                .amount(amount)
                .currency(SettlementConstants.CURRENCY_INR)
                .paymentMethod(request.getPaymentMethod())
                .paymentDate(payDate)
                .note(note)
                .status(SettlementStatus.PENDING_CONFIRMATION)
                .idempotencyKey(idemKey)
                .payloadHash(hash)
                .build());

        recordActivity(s, senderMember.getUser(), SettlementActivityType.CREATED,
                Map.of("amount", amount.toPlainString(), "method", request.getPaymentMethod().name()));

        eventPublisher.publishEvent(NotificationEvent.builder()
                .recipientId(receiverMember.getUser().getId())
                .actorId(userId)
                .type(NotificationType.SETTLEMENT_REQUESTED)
                .category(NotificationCategory.EXPENSES)
                .priority(NotificationPriority.HIGH)
                .title("Payment awaiting confirmation")
                .message(senderMember.getUser().getFullName() + " recorded a payment of " + formatInr(amount) + " to you.")
                .referenceType(SettlementConstants.REF_SETTLEMENT)
                .referenceId(s.getId())
                .deduplicationKey("set_req:" + s.getId())
                .build());

        realtimeService.publishExpenseEventAfterCommit(List.of(userId, receiverMember.getUser().getId()), "SETTLEMENT_CREATED", hid, s.getId());
        return toDTO(s, userId, loadAvatars(Set.of(userId, receiverMember.getUser().getId())));
    }

    @Override
    @Transactional(readOnly = true)
    public List<SettlementResponseDTO> listSettlements(UUID userId, String statusFilter) {
        HouseholdMember me = memberRepository.findActiveByUserId(userId).orElse(null);
        if (me == null) return List.of();
        List<Settlement> list = settlementRepository.findForUserInHousehold(me.getHousehold().getId(), userId);
        if (statusFilter != null && !statusFilter.isBlank() && !"ALL".equalsIgnoreCase(statusFilter)) {
            list = list.stream().filter(s -> s.getStatus().name().equalsIgnoreCase(statusFilter.trim())).toList();
        }
        Set<UUID> uids = new HashSet<>();
        list.forEach(s -> { uids.add(s.getSender().getId()); uids.add(s.getReceiver().getId()); });
        Map<UUID, String> avatars = loadAvatars(uids);
        return list.stream().map(s -> toDTO(s, userId, avatars)).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public SettlementHistoryResponseDTO getSettlementDetails(UUID userId, UUID settlementId) {
        Settlement s = settlementRepository.findByIdWithUsers(settlementId)
                .orElseThrow(() -> new SettlementNotFoundException("Settlement not found."));
        if (!s.getSender().getId().equals(userId) && !s.getReceiver().getId().equals(userId)) {
            throw new ForbiddenException("FORBIDDEN", "Only participants can view this settlement.");
        }
        List<SettlementActivityResponseDTO> acts = activityRepository.findBySettlementIdWithActor(settlementId).stream()
                .map(a -> SettlementActivityResponseDTO.builder()
                        .id(a.getId())
                        .settlementId(settlementId)
                        .actorId(a.getActor() != null ? a.getActor().getId() : null)
                        .actorName(a.getActor() != null ? a.getActor().getFullName() : "System")
                        .activityType(a.getActivityType())
                        .metadata(a.getMetadata())
                        .createdAt(a.getCreatedAt())
                        .build())
                .toList();
        return SettlementHistoryResponseDTO.builder()
                .settlement(toDTO(s, userId, loadAvatars(Set.of(s.getSender().getId(), s.getReceiver().getId()))))
                .activities(acts)
                .build();
    }

    @Override
    @Transactional
    public SettlementResponseDTO confirmSettlement(UUID userId, UUID settlementId, String note) {
        Settlement loaded = settlementRepository.findByIdWithUsers(settlementId)
                .orElseThrow(() -> new SettlementNotFoundException("Settlement not found."));
        UUID hid = loaded.getHousehold().getId();
        householdRepository.findByIdForUpdate(hid);
        Settlement s = settlementRepository.findByIdForUpdate(settlementId)
                .orElseThrow(() -> new SettlementNotFoundException("Settlement not found."));

        if (!s.getReceiver().getId().equals(userId)) {
            throw new ForbiddenException("RECEIVER_REQUIRED", "Only the payment receiver can confirm receipt.");
        }
        if (s.getStatus() != SettlementStatus.PENDING_CONFIRMATION) {
            throw new ConflictException("INVALID_STATE", "This settlement has already been processed.");
        }

        HouseholdMember senderMem = memberRepository
                .findByHouseholdIdAndUserIdAndMembershipStatus(hid, s.getSender().getId(), MembershipStatus.ACTIVE)
                .orElseThrow(() -> new BadRequestException("MEMBER_INACTIVE", "Sender is no longer an active member."));
        HouseholdMember recvMem = memberRepository
                .findByHouseholdIdAndUserIdAndMembershipStatus(hid, s.getReceiver().getId(), MembershipStatus.ACTIVE)
                .orElseThrow(() -> new BadRequestException("MEMBER_INACTIVE", "You are no longer an active member."));

        // Revalidate balances at confirmation time
        BigDecimal senderNet = balanceService.getMemberNetBalance(hid, s.getSender().getId());
        if (senderNet.compareTo(BigDecimal.ZERO) >= 0 || s.getAmount().compareTo(senderNet.abs()) > 0) {
            throw new ConflictException("BALANCE_CHANGED",
                    "Underlying balance changed since this payment was recorded. Please reconcile before confirming.");
        }

        s.setStatus(SettlementStatus.CONFIRMED);
        s.setConfirmedAt(clock.instant());
        s = settlementRepository.saveAndFlush(s);

        ledgerService.postBalancedTransaction(
                hid,
                LedgerSourceType.SETTLEMENT,
                s.getId(),
                1,
                null,
                "set_conf:" + s.getId(),
                List.of(
                        new LedgerService.EntrySpec(senderMem.getUser().getId(), senderMem.getId(), s.getAmount(), LedgerEntryType.SETTLEMENT_SENT),
                        new LedgerService.EntrySpec(recvMem.getUser().getId(), recvMem.getId(), s.getAmount().negate(), LedgerEntryType.SETTLEMENT_RECEIVED)
                )
        );

        recordActivity(s, recvMem.getUser(), SettlementActivityType.CONFIRMED,
                note != null && !note.isBlank() ? Map.of("note", note.trim()) : Map.of());

        eventPublisher.publishEvent(NotificationEvent.builder()
                .recipientId(s.getSender().getId())
                .actorId(userId)
                .type(NotificationType.SETTLEMENT_CONFIRMED)
                .category(NotificationCategory.EXPENSES)
                .priority(NotificationPriority.NORMAL)
                .title("Payment confirmed")
                .message(recvMem.getUser().getFullName() + " confirmed your payment of " + formatInr(s.getAmount()) + ".")
                .referenceType(SettlementConstants.REF_SETTLEMENT)
                .referenceId(s.getId())
                .deduplicationKey("set_ok:" + s.getId())
                .build());

        List<UUID> active = memberRepository.findActiveByHouseholdIdWithUser(hid).stream().map(m -> m.getUser().getId()).toList();
        realtimeService.publishExpenseEventAfterCommit(active, "SETTLEMENT_CONFIRMED", hid, s.getId());
        return toDTO(s, userId, loadAvatars(Set.of(s.getSender().getId(), s.getReceiver().getId())));
    }

    @Override
    @Transactional
    public SettlementResponseDTO rejectSettlement(UUID userId, UUID settlementId, String reason) {
        Settlement loaded = settlementRepository.findByIdWithUsers(settlementId)
                .orElseThrow(() -> new SettlementNotFoundException("Settlement not found."));
        UUID hid = loaded.getHousehold().getId();
        householdRepository.findByIdForUpdate(hid);
        Settlement s = settlementRepository.findByIdForUpdate(settlementId)
                .orElseThrow(() -> new SettlementNotFoundException("Settlement not found."));

        if (!s.getReceiver().getId().equals(userId)) {
            throw new ForbiddenException("RECEIVER_REQUIRED", "Only the payment receiver can reject this settlement.");
        }
        if (s.getStatus() != SettlementStatus.PENDING_CONFIRMATION) {
            throw new ConflictException("INVALID_STATE", "This settlement is no longer pending.");
        }
        s.setStatus(SettlementStatus.REJECTED);
        s.setRejectedAt(clock.instant());
        s = settlementRepository.saveAndFlush(s);

        recordActivity(s, s.getReceiver(), SettlementActivityType.REJECTED,
                reason != null && !reason.isBlank() ? Map.of("reason", reason.trim()) : Map.of());

        eventPublisher.publishEvent(NotificationEvent.builder()
                .recipientId(s.getSender().getId())
                .actorId(userId)
                .type(NotificationType.SETTLEMENT_REJECTED)
                .category(NotificationCategory.EXPENSES)
                .priority(NotificationPriority.NORMAL)
                .title("Payment rejected")
                .message(s.getReceiver().getFullName() + " could not confirm your payment of " + formatInr(s.getAmount()) + ".")
                .referenceType(SettlementConstants.REF_SETTLEMENT)
                .referenceId(s.getId())
                .deduplicationKey("set_rej:" + s.getId())
                .build());

        realtimeService.publishExpenseEventAfterCommit(List.of(s.getSender().getId(), userId), "SETTLEMENT_REJECTED", hid, s.getId());
        return toDTO(s, userId, loadAvatars(Set.of(s.getSender().getId(), s.getReceiver().getId())));
    }

    @Override
    @Transactional
    public SettlementResponseDTO cancelSettlement(UUID userId, UUID settlementId) {
        Settlement loaded = settlementRepository.findByIdWithUsers(settlementId)
                .orElseThrow(() -> new SettlementNotFoundException("Settlement not found."));
        UUID hid = loaded.getHousehold().getId();
        householdRepository.findByIdForUpdate(hid);
        Settlement s = settlementRepository.findByIdForUpdate(settlementId)
                .orElseThrow(() -> new SettlementNotFoundException("Settlement not found."));

        if (!s.getSender().getId().equals(userId)) {
            throw new ForbiddenException("SENDER_REQUIRED", "Only the sender can cancel this settlement request.");
        }
        if (s.getStatus() != SettlementStatus.PENDING_CONFIRMATION) {
            throw new ConflictException("INVALID_STATE", "Only pending settlements can be cancelled.");
        }
        s.setStatus(SettlementStatus.CANCELLED);
        s.setCancelledAt(clock.instant());
        s = settlementRepository.saveAndFlush(s);

        recordActivity(s, s.getSender(), SettlementActivityType.CANCELLED, Map.of());

        eventPublisher.publishEvent(NotificationEvent.builder()
                .recipientId(s.getReceiver().getId())
                .actorId(userId)
                .type(NotificationType.SETTLEMENT_CANCELLED)
                .category(NotificationCategory.EXPENSES)
                .priority(NotificationPriority.LOW)
                .title("Payment request cancelled")
                .message(s.getSender().getFullName() + " cancelled the payment record of " + formatInr(s.getAmount()) + ".")
                .referenceType(SettlementConstants.REF_SETTLEMENT)
                .referenceId(s.getId())
                .deduplicationKey("set_can:" + s.getId())
                .build());

        realtimeService.publishExpenseEventAfterCommit(List.of(userId, s.getReceiver().getId()), "SETTLEMENT_CANCELLED", hid, s.getId());
        return toDTO(s, userId, loadAvatars(Set.of(userId, s.getReceiver().getId())));
    }

    private void recordActivity(Settlement s, com.flatsync.user.entity.User actor, SettlementActivityType type, Map<String, Object> meta) {
        activityRepository.save(SettlementActivity.builder()
                .settlement(s)
                .actor(actor)
                .activityType(type)
                .metadata(meta)
                .build());
    }

    private SettlementResponseDTO toDTO(Settlement s, UUID viewerId, Map<UUID, String> avatars) {
        boolean isSender = s.getSender().getId().equals(viewerId);
        boolean isReceiver = s.getReceiver().getId().equals(viewerId);
        boolean pending = s.getStatus() == SettlementStatus.PENDING_CONFIRMATION;
        UUID pendingCorrId = correctionRepository
                .findBySettlementIdAndStatus(s.getId(), SettlementCorrectionStatus.PENDING)
                .map(c -> c.getId()).orElse(null);

        return SettlementResponseDTO.builder()
                .id(s.getId())
                .householdId(s.getHousehold().getId())
                .senderId(s.getSender().getId())
                .senderName(s.getSender().getFullName())
                .senderAvatarUrl(avatars.get(s.getSender().getId()))
                .receiverId(s.getReceiver().getId())
                .receiverName(s.getReceiver().getFullName())
                .receiverAvatarUrl(avatars.get(s.getReceiver().getId()))
                .amount(s.getAmount())
                .currency(s.getCurrency())
                .paymentMethod(s.getPaymentMethod())
                .paymentDate(s.getPaymentDate())
                .note(s.getNote())
                .status(s.getStatus())
                .incoming(isReceiver)
                .canConfirm(isReceiver && pending)
                .canReject(isReceiver && pending)
                .canCancel(isSender && pending)
                .canRequestCorrection(s.getStatus() == SettlementStatus.CONFIRMED && pendingCorrId == null)
                .pendingCorrectionId(pendingCorrId)
                .confirmedAt(s.getConfirmedAt())
                .rejectedAt(s.getRejectedAt())
                .cancelledAt(s.getCancelledAt())
                .createdAt(s.getCreatedAt())
                .build();
    }

    private Map<UUID, String> loadAvatars(Set<UUID> uids) {
        Map<UUID, String> map = new HashMap<>();
        if (!uids.isEmpty()) {
            for (UserProfile p : userProfileRepository.findAllByUserIdInWithUser(List.copyOf(uids))) {
                if (p.getProfileImageKey() != null && !p.getProfileImageKey().isBlank()) {
                    map.put(p.getUser().getId(), "/api/v1/files/avatars/" + p.getProfileImageKey());
                }
            }
        }
        return map;
    }

    private String formatInr(BigDecimal val) {
        NumberFormat nf = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));
        nf.setMaximumFractionDigits(val.stripTrailingZeros().scale() > 0 ? 2 : 0);
        nf.setMinimumFractionDigits(0);
        return nf.format(val);
    }
}
