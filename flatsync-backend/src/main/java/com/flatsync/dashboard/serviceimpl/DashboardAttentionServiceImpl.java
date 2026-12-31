package com.flatsync.dashboard.serviceimpl;

import com.flatsync.balance.service.BalanceService;
import com.flatsync.connection.responsedtos.ConnectionRequestResponseDTO;
import com.flatsync.connection.service.ConnectionService;
import com.flatsync.dashboard.constants.DashboardConstants;
import com.flatsync.dashboard.enums.AttentionPriority;
import com.flatsync.dashboard.enums.AttentionType;
import com.flatsync.dashboard.enums.DashboardActionType;
import com.flatsync.dashboard.mapper.DashboardMapper;
import com.flatsync.dashboard.responsedtos.AttentionItemResponseDTO;
import com.flatsync.dashboard.responsedtos.AttentionSummaryResponseDTO;
import com.flatsync.dashboard.service.DashboardAttentionService;
import com.flatsync.expense.enums.ExpenseStatus;
import com.flatsync.expense.responsedtos.ExpenseResponseDTO;
import com.flatsync.expense.requestdtos.ExpenseFilterRequestDTO;
import com.flatsync.expense.service.ExpenseService;
import com.flatsync.household.entity.HouseholdMember;
import com.flatsync.household.enums.HouseholdRole;
import com.flatsync.household.repository.HouseholdMemberRepository;
import com.flatsync.household.responsedtos.AdminTransferResponseDTO;
import com.flatsync.household.responsedtos.HouseholdInvitationResponseDTO;
import com.flatsync.household.responsedtos.HouseholdJoinRequestResponseDTO;
import com.flatsync.household.service.HouseholdInvitationService;
import com.flatsync.household.service.HouseholdJoinRequestService;
import com.flatsync.household.service.HouseholdMemberService;
import com.flatsync.listing.enums.ListingStatus;
import com.flatsync.listing.responsedtos.ListingSummaryResponseDTO;
import com.flatsync.listing.responsedtos.MyListingsPageResponseDTO;
import com.flatsync.listing.service.ListingService;
import com.flatsync.messaging.responsedtos.ConversationSummaryResponseDTO;
import com.flatsync.messaging.service.ConversationService;
import com.flatsync.settlement.entity.SettlementCorrection;
import com.flatsync.settlement.enums.SettlementCorrectionStatus;
import com.flatsync.settlement.repository.SettlementCorrectionRepository;
import com.flatsync.settlement.responsedtos.SettlementResponseDTO;
import com.flatsync.settlement.service.SettlementService;
import com.flatsync.task.enums.TaskStatus;
import com.flatsync.task.requestdtos.TaskFilterRequestDTO;
import com.flatsync.task.responsedtos.TaskResponseDTO;
import com.flatsync.task.service.TaskService;
import com.flatsync.taskswap.enums.TaskSwapStatus;
import com.flatsync.taskswap.responsedtos.TaskSwapResponseDTO;
import com.flatsync.taskswap.service.TaskSwapService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class DashboardAttentionServiceImpl implements DashboardAttentionService {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH);

    private final HouseholdMemberRepository memberRepository;
    private final HouseholdJoinRequestService joinRequestService;
    private final HouseholdInvitationService invitationService;
    private final HouseholdMemberService householdMemberService;
    private final TaskService taskService;
    private final TaskSwapService taskSwapService;
    private final ExpenseService expenseService;
    private final BalanceService balanceService;
    private final SettlementService settlementService;
    private final SettlementCorrectionRepository correctionRepository;
    private final ConnectionService connectionService;
    private final ConversationService conversationService;
    private final ListingService listingService;
    private final DashboardMapper mapper;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public List<AttentionItemResponseDTO> collectAllItems(UUID userId) {
        Instant now = clock.instant();
        ZoneId hhZone = ZoneId.of(DashboardConstants.DEFAULT_TIMEZONE);
        LocalDate today = now.atZone(hhZone).toLocalDate();

        Map<String, AttentionItemResponseDTO> dedup = new LinkedHashMap<>();
        HouseholdMember activeMember = memberRepository.findActiveByUserId(userId).orElse(null);

        if (activeMember != null) {
            UUID hid = activeMember.getHousehold().getId();
            String hhName = activeMember.getHousehold().getName();
            boolean isAdmin = activeMember.getRole() == HouseholdRole.ADMIN;

            collectTasks(userId, hhZone, today, now, dedup);
            collectTaskSwaps(userId, now, dedup);
            collectFinancialItems(userId, hid, now, dedup);
            if (isAdmin) {
                collectAdminJoinRequests(userId, hid, hhName, now, dedup);
            }
        } else {
            // Case 6: former member with unresolved obligations (restricted financial access only)
            collectFormerMemberObligations(userId, now, dedup);
        }

        // Cross-household / non-household actionable items
        collectHouseholdInvitations(userId, now, dedup);
        collectAdminTransfer(userId, now, dedup);
        collectConnectionRequests(userId, now, dedup);
        collectPropertyEnquiries(userId, now, dedup);
        collectExpiringListings(userId, now, dedup);

        List<AttentionItemResponseDTO> items = new ArrayList<>(dedup.values());
        items.sort(Comparator
                .comparingInt(AttentionItemResponseDTO::getPriorityRank)
                .thenComparing(this::stableTimeOrder)
                .thenComparing(AttentionItemResponseDTO::getId));
        return items;
    }

    private Instant stableTimeOrder(AttentionItemResponseDTO item) {
        if (item.getSortTimestamp() == null) return Instant.EPOCH;
        // Older overdue/due tasks surface first; newer requests surface first within same rank
        if (item.getPriority() == AttentionPriority.OVERDUE || item.getPriority() == AttentionPriority.DUE_TODAY) {
            return item.getSortTimestamp();
        }
        return Instant.ofEpochMilli(Long.MAX_VALUE - Math.max(0L, item.getSortTimestamp().toEpochMilli()));
    }

    @Override
    @Transactional(readOnly = true)
    public AttentionSummaryResponseDTO getAttentionSummary(UUID userId, int page, int size, String category) {
        List<AttentionItemResponseDTO> all = collectAllItems(userId);
        Map<String, Integer> catCounts = new LinkedHashMap<>();
        catCounts.put("ALL", all.size());
        for (AttentionItemResponseDTO item : all) {
            catCounts.merge(item.getCategory(), 1, Integer::sum);
        }

        List<AttentionItemResponseDTO> filtered = all;
        if (category != null && !category.isBlank() && !"ALL".equalsIgnoreCase(category.trim())) {
            String norm = category.trim().toUpperCase(Locale.ENGLISH);
            filtered = all.stream().filter(i -> norm.equals(i.getCategory())).toList();
        }

        int total = filtered.size();
        int safePage = Math.max(0, page);
        int safeSize = Math.max(1, size);
        int fromIdx = Math.min(safePage * safeSize, total);
        int toIdx = Math.min(fromIdx + safeSize, total);
        List<AttentionItemResponseDTO> slice = filtered.subList(fromIdx, toIdx);

        return AttentionSummaryResponseDTO.builder()
                .totalCount(total)
                .page(safePage)
                .size(safeSize)
                .hasMore(toIdx < total)
                .remainingCount(Math.max(0, total - toIdx))
                .categoryCounts(catCounts)
                .items(slice)
                .build();
    }

    private void collectTasks(UUID userId, ZoneId hhZone, LocalDate today, Instant now, Map<String, AttentionItemResponseDTO> dedup) {
        try {
            var page = taskService.listTasks(userId, TaskFilterRequestDTO.builder()
                    .scope("MINE")
                    .sort("DUE_ASC")
                    .build());
            if (page == null || page.getItems() == null) return;
            for (TaskResponseDTO t : page.getItems()) {
                if (t.getId() == null || t.isProjected()) continue;
                if (t.getStatus() == TaskStatus.COMPLETED || t.getStatus() == TaskStatus.CANCELLED) continue;
                LocalDate dueDate = t.getDueAt() != null ? t.getDueAt().atZone(hhZone).toLocalDate() : null;
                boolean isOverdue = t.isOverdue() || (dueDate != null && dueDate.isBefore(today));
                boolean isDueToday = !isOverdue && dueDate != null && dueDate.equals(today);
                if (!isOverdue && !isDueToday) continue;

                String dueLabel = t.getDueAt() != null
                        ? (isOverdue
                            ? "Overdue · " + t.getDueAt().atZone(hhZone).toLocalDate().format(DATE_FMT)
                            : "Due today at " + t.getDueAt().atZone(hhZone).toLocalTime().format(TIME_FMT))
                        : (isOverdue ? "Overdue" : "Due today");

                String key = "task:" + t.getId();
                dedup.putIfAbsent(key, AttentionItemResponseDTO.builder()
                        .id(key)
                        .dedupKey(key)
                        .type(isOverdue ? AttentionType.OVERDUE_TASK : AttentionType.TASK_DUE_TODAY)
                        .priority(isOverdue ? AttentionPriority.OVERDUE : AttentionPriority.DUE_TODAY)
                        .priorityRank((isOverdue ? AttentionPriority.OVERDUE : AttentionPriority.DUE_TODAY).getRank())
                        .category("TASKS")
                        .title(t.getTitle())
                        .subtitle(dueLabel + (t.getCategoryLabel() != null ? " · " + t.getCategoryLabel() : ""))
                        .timestampLabel(dueLabel)
                        .sortTimestamp(t.getDueAt() != null ? t.getDueAt() : now)
                        .actionLabel("Complete")
                        .actionType(DashboardActionType.COMPLETE_TASK)
                        .navigateTo("/tasks")
                        .referenceId(t.getId())
                        .overdue(isOverdue)
                        .build());
            }
        } catch (Exception ex) {
            log.warn("Dashboard attention task fetch failed for user {}: {}", userId, ex.getMessage());
        }
    }

    private void collectTaskSwaps(UUID userId, Instant now, Map<String, AttentionItemResponseDTO> dedup) {
        try {
            List<TaskSwapResponseDTO> swaps = taskSwapService.listSwaps(userId);
            for (TaskSwapResponseDTO sw : swaps) {
                if (!sw.isIncoming() || sw.getStatus() != TaskSwapStatus.PENDING) continue;
                String key = "swap:" + sw.getId();
                String requester = sw.getRequesterName() != null ? sw.getRequesterName() : "A flatmate";
                dedup.putIfAbsent(key, AttentionItemResponseDTO.builder()
                        .id(key)
                        .dedupKey(key)
                        .type(AttentionType.TASK_SWAP_REQUEST)
                        .priority(AttentionPriority.TIME_SENSITIVE_REQUEST)
                        .priorityRank(AttentionPriority.TIME_SENSITIVE_REQUEST.getRank())
                        .category("TASKS")
                        .title("Task swap request")
                        .subtitle(requester + " wants to swap \"" + sw.getOfferedTaskTitle() + "\" with \"" + sw.getRequestedTaskTitle() + "\".")
                        .timestampLabel(mapper.formatRelativeTime(sw.getCreatedAt(), now))
                        .sortTimestamp(sw.getCreatedAt() != null ? sw.getCreatedAt() : now)
                        .actionLabel("Respond")
                        .actionType(DashboardActionType.RESPOND_SWAP)
                        .navigateTo("/tasks")
                        .referenceId(sw.getId())
                        .secondaryReferenceId(sw.getRequestedTaskId())
                        .actorName(requester)
                        .actorAvatarUrl(sw.getRequesterAvatarUrl())
                        .build());
            }
        } catch (Exception ex) {
            log.warn("Dashboard attention swap fetch failed for user {}: {}", userId, ex.getMessage());
        }
    }

    private void collectFinancialItems(UUID userId, UUID householdId, Instant now, Map<String, AttentionItemResponseDTO> dedup) {
        try {
            // 1. Incoming settlement confirmations
            List<SettlementResponseDTO> settlements = settlementService.listSettlements(userId, "PENDING_CONFIRMATION");
            for (SettlementResponseDTO s : settlements) {
                if (!s.isIncoming() || !s.isCanConfirm()) continue;
                String key = "settlement:" + s.getId();
                dedup.putIfAbsent(key, AttentionItemResponseDTO.builder()
                        .id(key)
                        .dedupKey(key)
                        .type(AttentionType.SETTLEMENT_CONFIRMATION)
                        .priority(AttentionPriority.FINANCIAL_CONFIRMATION)
                        .priorityRank(AttentionPriority.FINANCIAL_CONFIRMATION.getRank())
                        .category("FINANCIAL")
                        .title("Payment confirmation")
                        .subtitle(s.getSenderName() + " recorded a payment of " + mapper.formatInr(s.getAmount()) + " to you.")
                        .timestampLabel(mapper.formatRelativeTime(s.getCreatedAt(), now))
                        .sortTimestamp(s.getCreatedAt() != null ? s.getCreatedAt() : now)
                        .actionLabel("Review")
                        .actionType(DashboardActionType.REVIEW_SETTLEMENT)
                        .navigateTo("/expenses")
                        .referenceId(s.getId())
                        .actorName(s.getSenderName())
                        .actorAvatarUrl(s.getSenderAvatarUrl())
                        .amount(s.getAmount())
                        .paymentMethod(s.getPaymentMethod() != null ? s.getPaymentMethod().name() : null)
                        .build());
            }
        } catch (Exception ex) {
            log.warn("Dashboard attention settlements fetch failed for user {}: {}", userId, ex.getMessage());
        }

        try {
            // 2. Pending payer confirmations on expenses
            var expSummary = expenseService.listExpenses(userId, ExpenseFilterRequestDTO.builder()
                    .limit(20)
                    .includeReversed(false)
                    .build());
            if (expSummary != null && expSummary.getItems() != null) {
                for (ExpenseResponseDTO e : expSummary.getItems()) {
                    if (e.getStatus() != ExpenseStatus.PENDING_PAYER_CONFIRMATION || !e.isCanConfirmPayer()) continue;
                    String key = "payer-expense:" + e.getId();
                    dedup.putIfAbsent(key, AttentionItemResponseDTO.builder()
                            .id(key)
                            .dedupKey(key)
                            .type(AttentionType.PAYER_CONFIRMATION)
                            .priority(AttentionPriority.FINANCIAL_CONFIRMATION)
                            .priorityRank(AttentionPriority.FINANCIAL_CONFIRMATION.getRank())
                            .category("FINANCIAL")
                            .title("Confirm expense payment")
                            .subtitle(e.getCreatedByName() + " listed you as payer for \"" + e.getTitle() + "\" (" + mapper.formatInr(e.getTotalAmount()) + ").")
                            .timestampLabel(mapper.formatRelativeTime(e.getCreatedAt(), now))
                            .sortTimestamp(e.getCreatedAt() != null ? e.getCreatedAt() : now)
                            .actionLabel("Review")
                            .actionType(DashboardActionType.REVIEW_PAYER_EXPENSE)
                            .navigateTo("/expenses")
                            .referenceId(e.getId())
                            .actorName(e.getCreatedByName())
                            .amount(e.getTotalAmount())
                            .build());
                }
            }
        } catch (Exception ex) {
            log.warn("Dashboard attention payer expenses fetch failed for user {}: {}", userId, ex.getMessage());
        }

        try {
            // 3. Pending settlement corrections where user is the counterparty
            List<SettlementCorrection> corrections = correctionRepository.findByHouseholdAndStatus(
                    householdId, SettlementCorrectionStatus.PENDING);
            for (SettlementCorrection c : corrections) {
                UUID reqId = c.getRequestedBy().getId();
                UUID sSender = c.getSettlement().getSender().getId();
                UUID sReceiver = c.getSettlement().getReceiver().getId();
                boolean isCounterparty = (userId.equals(sSender) || userId.equals(sReceiver)) && !userId.equals(reqId);
                if (!isCounterparty) continue;

                String key = "correction:" + c.getId();
                dedup.putIfAbsent(key, AttentionItemResponseDTO.builder()
                        .id(key)
                        .dedupKey(key)
                        .type(AttentionType.SETTLEMENT_CORRECTION)
                        .priority(AttentionPriority.FINANCIAL_CONFIRMATION)
                        .priorityRank(AttentionPriority.FINANCIAL_CONFIRMATION.getRank())
                        .category("FINANCIAL")
                        .title("Settlement correction request")
                        .subtitle(c.getRequestedBy().getFullName() + " requested reversing a "
                                + mapper.formatInr(c.getSettlement().getAmount()) + " settlement.")
                        .timestampLabel(mapper.formatRelativeTime(c.getCreatedAt(), now))
                        .sortTimestamp(c.getCreatedAt() != null ? c.getCreatedAt() : now)
                        .actionLabel("Review")
                        .actionType(DashboardActionType.REVIEW_CORRECTION)
                        .navigateTo("/expenses")
                        .referenceId(c.getId())
                        .secondaryReferenceId(c.getSettlement().getId())
                        .actorName(c.getRequestedBy().getFullName())
                        .amount(c.getSettlement().getAmount())
                        .build());
            }
        } catch (Exception ex) {
            log.warn("Dashboard attention corrections fetch failed for user {}: {}", userId, ex.getMessage());
        }

        try {
            // 4. Actionable payable balance (only when net balance < 0 and not already covered by pending sent)
            BigDecimal net = balanceService.getMemberNetBalance(householdId, userId);
            if (net != null && net.compareTo(BigDecimal.ZERO) < 0) {
                var bal = balanceService.getMyBalances(userId);
                BigDecimal pendingSent = bal != null && bal.getMyPendingSent() != null ? bal.getMyPendingSent() : BigDecimal.ZERO;
                BigDecimal uncovered = net.abs().subtract(pendingSent);
                if (uncovered.compareTo(BigDecimal.ZERO) > 0) {
                    String key = "balance:" + householdId;
                    dedup.putIfAbsent(key, AttentionItemResponseDTO.builder()
                            .id(key)
                            .dedupKey(key)
                            .type(AttentionType.OUTSTANDING_BALANCE)
                            .priority(AttentionPriority.OTHER_PENDING)
                            .priorityRank(AttentionPriority.OTHER_PENDING.getRank())
                            .category("FINANCIAL")
                            .title("Outstanding balance")
                            .subtitle("You owe " + mapper.formatInr(uncovered) + " in your household ledger.")
                            .timestampLabel("Current balance")
                            .sortTimestamp(now)
                            .actionLabel("Settle up")
                            .actionType(DashboardActionType.SETTLE_UP)
                            .navigateTo("/expenses")
                            .referenceId(householdId)
                            .amount(uncovered)
                            .build());
                }
            }
        } catch (Exception ex) {
            log.warn("Dashboard attention balance fetch failed for user {}: {}", userId, ex.getMessage());
        }
    }

    private void collectFormerMemberObligations(UUID userId, Instant now, Map<String, AttentionItemResponseDTO> dedup) {
        try {
            List<HouseholdMember> former = memberRepository.findFormerMembershipsByUserId(userId);
            for (HouseholdMember hm : former) {
                UUID hid = hm.getHousehold().getId();
                BigDecimal net = balanceService.getMemberNetBalance(hid, userId);
                if (net != null && net.compareTo(BigDecimal.ZERO) != 0) {
                    String key = "former-balance:" + hid;
                    String desc = net.compareTo(BigDecimal.ZERO) < 0
                            ? "You have an unresolved payable balance of " + mapper.formatInr(net.abs()) + " from a previous household."
                            : "You have " + mapper.formatInr(net) + " receivable from a previous household.";
                    dedup.putIfAbsent(key, AttentionItemResponseDTO.builder()
                            .id(key)
                            .dedupKey(key)
                            .type(AttentionType.OUTSTANDING_BALANCE)
                            .priority(AttentionPriority.FINANCIAL_CONFIRMATION)
                            .priorityRank(AttentionPriority.FINANCIAL_CONFIRMATION.getRank())
                            .category("FINANCIAL")
                            .title("Unresolved previous balance")
                            .subtitle(desc)
                            .timestampLabel("Previous household")
                            .sortTimestamp(hm.getLeftAt() != null ? hm.getLeftAt() : now)
                            .actionLabel("View details")
                            .actionType(DashboardActionType.SETTLE_UP)
                            .navigateTo("/expenses")
                            .referenceId(hid)
                            .amount(net.abs())
                            .build());
                    break;
                }
            }
        } catch (Exception ex) {
            log.warn("Dashboard former member balance check failed for user {}: {}", userId, ex.getMessage());
        }
    }

    private void collectAdminJoinRequests(UUID userId, UUID householdId, String hhName, Instant now, Map<String, AttentionItemResponseDTO> dedup) {
        try {
            List<HouseholdJoinRequestResponseDTO> reqs = joinRequestService.listForHousehold(userId, householdId);
            for (HouseholdJoinRequestResponseDTO r : reqs) {
                String key = "join-req:" + r.getId();
                dedup.putIfAbsent(key, AttentionItemResponseDTO.builder()
                        .id(key)
                        .dedupKey(key)
                        .type(AttentionType.HOUSEHOLD_JOIN_REQUEST)
                        .priority(AttentionPriority.TIME_SENSITIVE_REQUEST)
                        .priorityRank(AttentionPriority.TIME_SENSITIVE_REQUEST.getRank())
                        .category("HOUSEHOLD")
                        .title("Household join request")
                        .subtitle(r.getApplicantName() + " requested to join " + hhName + ".")
                        .timestampLabel(mapper.formatRelativeTime(r.getCreatedAt(), now))
                        .sortTimestamp(r.getCreatedAt() != null ? r.getCreatedAt() : now)
                        .actionLabel("Review")
                        .actionType(DashboardActionType.REVIEW_JOIN_REQUEST)
                        .navigateTo("/my-flat")
                        .referenceId(r.getId())
                        .secondaryReferenceId(householdId)
                        .actorName(r.getApplicantName())
                        .actorAvatarUrl(r.getApplicantAvatarUrl())
                        .build());
            }
        } catch (Exception ex) {
            log.warn("Dashboard attention join requests fetch failed for user {}: {}", userId, ex.getMessage());
        }
    }

    private void collectHouseholdInvitations(UUID userId, Instant now, Map<String, AttentionItemResponseDTO> dedup) {
        try {
            List<HouseholdInvitationResponseDTO> invs = invitationService.listMyPendingInvitations(userId);
            for (HouseholdInvitationResponseDTO inv : invs) {
                String key = "invitation:" + inv.getId();
                dedup.putIfAbsent(key, AttentionItemResponseDTO.builder()
                        .id(key)
                        .dedupKey(key)
                        .type(AttentionType.HOUSEHOLD_INVITATION)
                        .priority(AttentionPriority.TIME_SENSITIVE_REQUEST)
                        .priorityRank(AttentionPriority.TIME_SENSITIVE_REQUEST.getRank())
                        .category("HOUSEHOLD")
                        .title("Household invitation")
                        .subtitle((inv.getInvitedByName() != null ? inv.getInvitedByName() : "A member")
                                + " invited you to join " + inv.getHouseholdName() + ".")
                        .timestampLabel(mapper.formatRelativeTime(inv.getCreatedAt(), now))
                        .sortTimestamp(inv.getCreatedAt() != null ? inv.getCreatedAt() : now)
                        .actionLabel("Review")
                        .actionType(DashboardActionType.REVIEW_INVITATION)
                        .navigateTo("/join-flat")
                        .referenceId(inv.getId())
                        .secondaryReferenceId(inv.getHouseholdId())
                        .actorName(inv.getInvitedByName())
                        .build());
            }
        } catch (Exception ex) {
            log.warn("Dashboard attention invitations fetch failed for user {}: {}", userId, ex.getMessage());
        }
    }

    private void collectAdminTransfer(UUID userId, Instant now, Map<String, AttentionItemResponseDTO> dedup) {
        try {
            AdminTransferResponseDTO xfer = householdMemberService.getPendingTransferForUser(userId);
            if (xfer == null || !userId.equals(xfer.getToMemberId())) return;
            String key = "admin-transfer:" + xfer.getId();
            dedup.putIfAbsent(key, AttentionItemResponseDTO.builder()
                    .id(key)
                    .dedupKey(key)
                    .type(AttentionType.ADMIN_TRANSFER)
                    .priority(AttentionPriority.TIME_SENSITIVE_REQUEST)
                    .priorityRank(AttentionPriority.TIME_SENSITIVE_REQUEST.getRank())
                    .category("HOUSEHOLD")
                    .title("Admin transfer request")
                    .subtitle(xfer.getFromAdminName() + " wants to transfer admin role for " + xfer.getHouseholdName() + " to you.")
                    .timestampLabel(mapper.formatRelativeTime(xfer.getCreatedAt(), now))
                    .sortTimestamp(xfer.getCreatedAt() != null ? xfer.getCreatedAt() : now)
                    .actionLabel("Respond")
                    .actionType(DashboardActionType.REVIEW_ADMIN_TRANSFER)
                    .navigateTo("/my-flat")
                    .referenceId(xfer.getId())
                    .secondaryReferenceId(xfer.getHouseholdId())
                    .actorName(xfer.getFromAdminName())
                    .build());
        } catch (Exception ex) {
            log.warn("Dashboard attention admin transfer fetch failed for user {}: {}", userId, ex.getMessage());
        }
    }

    private void collectConnectionRequests(UUID userId, Instant now, Map<String, AttentionItemResponseDTO> dedup) {
        try {
            Page<ConnectionRequestResponseDTO> page = connectionService.getReceivedRequests(userId, 0, 15);
            if (page == null) return;
            for (ConnectionRequestResponseDTO req : page.getContent()) {
                String key = "connection:" + req.getRequestId();
                String place = req.getPrimaryLocality() != null && !req.getPrimaryLocality().isBlank()
                        ? req.getPrimaryLocality() + (req.getCity() != null ? ", " + req.getCity() : "")
                        : (req.getCity() != null ? req.getCity() : "");
                String matchPart = req.getCompatibilityScore() != null ? req.getCompatibilityScore() + "% match" : "";
                String sub = req.getDisplayName() + " sent you a connection request"
                        + (!place.isBlank() ? " · " + place : "")
                        + (!matchPart.isBlank() ? " · " + matchPart : "") + ".";
                dedup.putIfAbsent(key, AttentionItemResponseDTO.builder()
                        .id(key)
                        .dedupKey(key)
                        .type(AttentionType.CONNECTION_REQUEST)
                        .priority(AttentionPriority.OTHER_PENDING)
                        .priorityRank(AttentionPriority.OTHER_PENDING.getRank())
                        .category("FLATMATE")
                        .title("Connection request")
                        .subtitle(sub)
                        .timestampLabel(mapper.formatRelativeTime(req.getCreatedAt(), now))
                        .sortTimestamp(req.getCreatedAt() != null ? req.getCreatedAt() : now)
                        .actionLabel("Review")
                        .actionType(DashboardActionType.REVIEW_CONNECTION)
                        .navigateTo("/find-flatmate/requests")
                        .referenceId(req.getRequestId())
                        .secondaryReferenceId(req.getProfileId())
                        .actorName(req.getDisplayName())
                        .actorAvatarUrl(req.getAvatarUrl())
                        .build());
            }
        } catch (Exception ex) {
            log.warn("Dashboard attention connections fetch failed for user {}: {}", userId, ex.getMessage());
        }
    }

    private void collectPropertyEnquiries(UUID userId, Instant now, Map<String, AttentionItemResponseDTO> dedup) {
        try {
            List<ConversationSummaryResponseDTO> convs = conversationService.listConversations(userId, "ALL", null);
            for (ConversationSummaryResponseDTO c : convs) {
                if (!c.isIncomingPendingEnquiry()) continue;
                String key = "enquiry:" + c.getId();
                String listingTitle = c.getProperty() != null && c.getProperty().getTitle() != null
                        ? c.getProperty().getTitle()
                        : "your listing";
                String peerName = c.getPeer() != null && c.getPeer().getDisplayName() != null
                        ? c.getPeer().getDisplayName()
                        : "Someone";
                dedup.putIfAbsent(key, AttentionItemResponseDTO.builder()
                        .id(key)
                        .dedupKey(key)
                        .type(AttentionType.PROPERTY_ENQUIRY)
                        .priority(AttentionPriority.TIME_SENSITIVE_REQUEST)
                        .priorityRank(AttentionPriority.TIME_SENSITIVE_REQUEST.getRank())
                        .category("PROPERTY")
                        .title("Property enquiry")
                        .subtitle(peerName + " sent an enquiry about " + listingTitle + ".")
                        .timestampLabel(mapper.formatRelativeTime(c.getUpdatedAt() != null ? c.getUpdatedAt() : c.getLastMessageAt(), now))
                        .sortTimestamp(c.getUpdatedAt() != null ? c.getUpdatedAt() : now)
                        .actionLabel("View enquiry")
                        .actionType(DashboardActionType.VIEW_ENQUIRY)
                        .navigateTo("/messages/" + c.getId())
                        .referenceId(c.getId())
                        .actorName(peerName)
                        .actorAvatarUrl(c.getPeer() != null ? c.getPeer().getAvatarUrl() : null)
                        .build());
            }
        } catch (Exception ex) {
            log.warn("Dashboard attention enquiries fetch failed for user {}: {}", userId, ex.getMessage());
        }
    }

    private void collectExpiringListings(UUID userId, Instant now, Map<String, AttentionItemResponseDTO> dedup) {
        try {
            MyListingsPageResponseDTO listings = listingService.getMyListings(userId, ListingStatus.ACTIVE, null, "updated", 0, 20);
            if (listings == null || listings.getItems() == null) return;
            Instant threshold = now.plus(Duration.ofDays(DashboardConstants.EXPIRING_LISTING_DAYS));
            for (ListingSummaryResponseDTO l : listings.getItems()) {
                if (l.getExpiresAt() == null || l.getExpiresAt().isBefore(now) || l.getExpiresAt().isAfter(threshold)) {
                    continue;
                }
                long daysLeft = Math.max(0, Duration.between(now, l.getExpiresAt()).toDays());
                String expiryText = daysLeft == 0 ? "Expires today" : (daysLeft == 1 ? "Expires tomorrow" : "Expires in " + daysLeft + " days");
                String key = "listing-exp:" + l.getListingId();
                dedup.putIfAbsent(key, AttentionItemResponseDTO.builder()
                        .id(key)
                        .dedupKey(key)
                        .type(AttentionType.LISTING_EXPIRING)
                        .priority(AttentionPriority.OTHER_PENDING)
                        .priorityRank(AttentionPriority.OTHER_PENDING.getRank())
                        .category("PROPERTY")
                        .title("Listing expiring soon")
                        .subtitle((l.getListingTitle() != null ? l.getListingTitle() : "Your listing") + " · " + expiryText + ".")
                        .timestampLabel(expiryText)
                        .sortTimestamp(l.getExpiresAt())
                        .actionLabel("Manage listing")
                        .actionType(DashboardActionType.MANAGE_LISTING)
                        .navigateTo("/listings")
                        .referenceId(l.getListingId())
                        .build());
            }
        } catch (Exception ex) {
            log.warn("Dashboard attention expiring listings fetch failed for user {}: {}", userId, ex.getMessage());
        }
    }
}
