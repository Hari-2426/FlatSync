package com.flatsync.settlement.serviceimpl;

import com.flatsync.authentication.exception.ConflictException;
import com.flatsync.balance.enums.LedgerSourceType;
import com.flatsync.balance.repository.LedgerTransactionRepository;
import com.flatsync.balance.service.LedgerService;
import com.flatsync.exception.BadRequestException;
import com.flatsync.exception.ForbiddenException;
import com.flatsync.exception.ResourceNotFoundException;
import com.flatsync.expense.service.ExpenseRealtimeService;
import com.flatsync.household.repository.HouseholdRepository;
import com.flatsync.notification.enums.NotificationCategory;
import com.flatsync.notification.enums.NotificationPriority;
import com.flatsync.notification.enums.NotificationType;
import com.flatsync.notification.event.NotificationEvent;
import com.flatsync.settlement.constants.SettlementConstants;
import com.flatsync.settlement.entity.Settlement;
import com.flatsync.settlement.entity.SettlementActivity;
import com.flatsync.settlement.entity.SettlementCorrection;
import com.flatsync.settlement.enums.SettlementActivityType;
import com.flatsync.settlement.enums.SettlementCorrectionStatus;
import com.flatsync.settlement.enums.SettlementStatus;
import com.flatsync.settlement.exception.SettlementNotFoundException;
import com.flatsync.settlement.repository.SettlementActivityRepository;
import com.flatsync.settlement.repository.SettlementCorrectionRepository;
import com.flatsync.settlement.repository.SettlementRepository;
import com.flatsync.settlement.requestdtos.SettlementCorrectionRequestDTO;
import com.flatsync.settlement.responsedtos.SettlementResponseDTO;
import com.flatsync.settlement.service.SettlementCorrectionService;
import com.flatsync.settlement.service.SettlementService;
import com.flatsync.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SettlementCorrectionServiceImpl implements SettlementCorrectionService {

    private final HouseholdRepository householdRepository;
    private final SettlementRepository settlementRepository;
    private final SettlementCorrectionRepository correctionRepository;
    private final SettlementActivityRepository activityRepository;
    private final LedgerTransactionRepository txRepository;
    private final LedgerService ledgerService;
    private final SettlementService settlementService;
    private final UserRepository userRepository;
    private final ExpenseRealtimeService realtimeService;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    @Override
    @Transactional
    public SettlementResponseDTO requestCorrection(UUID userId, UUID settlementId, SettlementCorrectionRequestDTO request) {
        Settlement s = settlementRepository.findByIdWithUsers(settlementId)
                .orElseThrow(() -> new SettlementNotFoundException("Settlement not found."));
        if (!s.getSender().getId().equals(userId) && !s.getReceiver().getId().equals(userId)) {
            throw new ForbiddenException("FORBIDDEN", "Only settlement participants can request a correction.");
        }
        if (s.getStatus() != SettlementStatus.CONFIRMED) {
            throw new BadRequestException("NOT_CONFIRMED", "Only confirmed settlements can be corrected.");
        }
        if (correctionRepository.findBySettlementIdAndStatus(settlementId, SettlementCorrectionStatus.PENDING).isPresent()) {
            throw new ConflictException("CORRECTION_PENDING", "A correction request is already pending for this settlement.");
        }

        SettlementCorrection c = correctionRepository.saveAndFlush(SettlementCorrection.builder()
                .settlement(s)
                .requestedBy(userRepository.getReferenceById(userId))
                .reason(request.getReason().trim())
                .status(SettlementCorrectionStatus.PENDING)
                .build());

        activityRepository.save(SettlementActivity.builder()
                .settlement(s)
                .actor(c.getRequestedBy())
                .activityType(SettlementActivityType.CORRECTION_REQUESTED)
                .metadata(Map.of("reason", c.getReason()))
                .build());

        UUID otherId = s.getSender().getId().equals(userId) ? s.getReceiver().getId() : s.getSender().getId();
        eventPublisher.publishEvent(NotificationEvent.builder()
                .recipientId(otherId)
                .actorId(userId)
                .type(NotificationType.SETTLEMENT_CORRECTION_REQUESTED)
                .category(NotificationCategory.EXPENSES)
                .priority(NotificationPriority.HIGH)
                .title("Settlement correction requested")
                .message("A participant asked to reverse a confirmed settlement.")
                .referenceType(SettlementConstants.REF_SETTLEMENT)
                .referenceId(settlementId)
                .deduplicationKey("set_corr_req:" + c.getId())
                .build());

        return settlementService.getSettlementDetails(userId, settlementId).getSettlement();
    }

    @Override
    @Transactional
    public SettlementResponseDTO confirmCorrection(UUID userId, UUID correctionId) {
        SettlementCorrection c = correctionRepository.findByIdForUpdate(correctionId)
                .orElseThrow(() -> new ResourceNotFoundException("CORRECTION_NOT_FOUND", "Correction request not found."));
        if (c.getStatus() != SettlementCorrectionStatus.PENDING) {
            throw new ConflictException("INVALID_STATE", "Correction request is no longer pending.");
        }
        Settlement s = c.getSettlement();
        UUID hid = s.getHousehold().getId();
        householdRepository.findByIdForUpdate(hid);

        if (c.getRequestedBy().getId().equals(userId)) {
            throw new ForbiddenException("MUTUAL_APPROVAL_REQUIRED", "The other participant must confirm this correction.");
        }
        if (!s.getSender().getId().equals(userId) && !s.getReceiver().getId().equals(userId)) {
            throw new ForbiddenException("FORBIDDEN", "You are not a participant in this settlement.");
        }

        // Reverse original settlement ledger transaction via compensating entry
        txRepository.findTopBySourceTypeAndSourceIdOrderBySourceRevisionDesc(LedgerSourceType.SETTLEMENT, s.getId())
                .ifPresent(origTx -> ledgerService.reverseTransaction(
                        hid, origTx.getId(), LedgerSourceType.SETTLEMENT_CORRECTION, s.getId(), 2,
                        "set_corr_tx:" + c.getId()));

        c.setStatus(SettlementCorrectionStatus.CONFIRMED);
        c.setReviewedBy(userRepository.getReferenceById(userId));
        c.setReviewedAt(clock.instant());
        correctionRepository.saveAndFlush(c);

        activityRepository.save(SettlementActivity.builder()
                .settlement(s)
                .actor(c.getReviewedBy())
                .activityType(SettlementActivityType.CORRECTION_CONFIRMED)
                .metadata(Map.of())
                .build());

        eventPublisher.publishEvent(NotificationEvent.builder()
                .recipientId(c.getRequestedBy().getId())
                .actorId(userId)
                .type(NotificationType.SETTLEMENT_CORRECTION_CONFIRMED)
                .category(NotificationCategory.EXPENSES)
                .priority(NotificationPriority.NORMAL)
                .title("Settlement correction confirmed")
                .message("A compensating reversal was posted to the ledger.")
                .referenceType(SettlementConstants.REF_SETTLEMENT)
                .referenceId(s.getId())
                .deduplicationKey("set_corr_ok:" + c.getId())
                .build());

        realtimeService.publishExpenseEventAfterCommit(
                List.of(s.getSender().getId(), s.getReceiver().getId()), "SETTLEMENT_CORRECTED", hid, s.getId());
        return settlementService.getSettlementDetails(userId, s.getId()).getSettlement();
    }

    @Override
    @Transactional
    public SettlementResponseDTO rejectCorrection(UUID userId, UUID correctionId) {
        SettlementCorrection c = correctionRepository.findByIdForUpdate(correctionId)
                .orElseThrow(() -> new ResourceNotFoundException("CORRECTION_NOT_FOUND", "Correction request not found."));
        Settlement s = c.getSettlement();
        if (c.getRequestedBy().getId().equals(userId)
                || (!s.getSender().getId().equals(userId) && !s.getReceiver().getId().equals(userId))) {
            throw new ForbiddenException("FORBIDDEN", "Only the other participant can decline this correction.");
        }
        c.setStatus(SettlementCorrectionStatus.REJECTED);
        c.setReviewedBy(userRepository.getReferenceById(userId));
        c.setReviewedAt(clock.instant());
        correctionRepository.saveAndFlush(c);
        return settlementService.getSettlementDetails(userId, s.getId()).getSettlement();
    }
}
