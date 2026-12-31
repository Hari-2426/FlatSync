package com.flatsync.expense.serviceimpl;

import com.flatsync.authentication.exception.ConflictException;
import com.flatsync.balance.entity.LedgerTransaction;
import com.flatsync.balance.enums.LedgerEntryType;
import com.flatsync.balance.enums.LedgerSourceType;
import com.flatsync.balance.repository.LedgerTransactionRepository;
import com.flatsync.balance.service.BalanceService;
import com.flatsync.balance.service.LedgerService;
import com.flatsync.exception.BadRequestException;
import com.flatsync.exception.ForbiddenException;
import com.flatsync.exception.ResourceNotFoundException;
import com.flatsync.expense.constants.ExpenseConstants;
import com.flatsync.expense.entity.Expense;
import com.flatsync.expense.entity.ExpenseRevision;
import com.flatsync.expense.entity.ExpenseSplit;
import com.flatsync.expense.enums.ExpenseCategory;
import com.flatsync.expense.enums.ExpenseRevisionAction;
import com.flatsync.expense.enums.ExpenseStatus;
import com.flatsync.expense.exception.ExpenseNotFoundException;
import com.flatsync.expense.repository.ExpenseRepository;
import com.flatsync.expense.repository.ExpenseRevisionRepository;
import com.flatsync.expense.repository.ExpenseSplitRepository;
import com.flatsync.expense.requestdtos.CreateExpenseRequestDTO;
import com.flatsync.expense.requestdtos.ExpenseFilterRequestDTO;
import com.flatsync.expense.requestdtos.ExpenseSplitRequestDTO;
import com.flatsync.expense.requestdtos.UpdateExpenseRequestDTO;
import com.flatsync.expense.responsedtos.ExpenseDetailsResponseDTO;
import com.flatsync.expense.responsedtos.ExpenseResponseDTO;
import com.flatsync.expense.responsedtos.ExpenseSplitResponseDTO;
import com.flatsync.expense.responsedtos.ExpenseSummaryResponseDTO;
import com.flatsync.expense.service.ExpenseRealtimeService;
import com.flatsync.expense.service.ExpenseService;
import com.flatsync.expense.service.ExpenseSplitService;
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
import com.flatsync.settlement.repository.SettlementRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ExpenseServiceImpl implements ExpenseService {

    private final HouseholdRepository householdRepository;
    private final HouseholdMemberRepository memberRepository;
    private final ExpenseRepository expenseRepository;
    private final ExpenseSplitRepository splitRepository;
    private final ExpenseRevisionRepository revisionRepository;
    private final LedgerTransactionRepository txRepository;
    private final LedgerService ledgerService;
    private final BalanceService balanceService;
    private final ExpenseSplitService splitService;
    private final ExpenseRealtimeService realtimeService;
    private final ExpenseValidator validator;
    private final SettlementRepository settlementRepository;
    private final UserProfileRepository userProfileRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    @Override
    @Transactional
    public ExpenseResponseDTO createExpense(UUID userId, CreateExpenseRequestDTO request) {
        HouseholdMember creatorMember = memberRepository.findActiveByUserId(userId)
                .orElseThrow(() -> new BadRequestException("NO_ACTIVE_HOUSEHOLD", "Create or join a household first."));
        UUID hid = creatorMember.getHousehold().getId();

        // Consistent locking order: household row FIRST for all financial & membership operations
        Household household = householdRepository.findByIdForUpdate(hid)
                .orElseThrow(() -> new BadRequestException("HOUSEHOLD_NOT_FOUND", "Household not found."));
        if (household.getStatus() != com.flatsync.household.enums.HouseholdStatus.ACTIVE) {
            throw new BadRequestException("HOUSEHOLD_ARCHIVED", "Cannot add expenses to an archived household.");
        }

        String title = validator.requireClean(request.getTitle(), "Expense title", 160);
        String desc = validator.cleanOptional(request.getDescription(), 1000);
        validator.validatePositiveAmount(request.getTotalAmount(), "Expense amount");
        BigDecimal total = request.getTotalAmount().setScale(2, RoundingMode.HALF_UP);
        ExpenseCategory category = request.getCategory() != null ? request.getCategory() : ExpenseCategory.OTHER;
        UUID paidById = request.getPaidByUserId() != null ? request.getPaidByUserId() : userId;
        LocalDate expDate = request.getExpenseDate() != null
                ? request.getExpenseDate()
                : clock.instant().atZone(ZoneId.of(ExpenseConstants.DEFAULT_TIMEZONE)).toLocalDate();

        String idemKey = validator.cleanOptional(request.getIdempotencyKey(), 120);
        String payloadHash = validator.sha256(
                title + "|" + total + "|" + category + "|" + paidById + "|" + expDate + "|"
                        + request.getSplitType() + "|" + request.getParticipants().stream()
                        .map(p -> p.getMemberId() + ":" + p.getAmount() + ":" + p.getPercentage())
                        .sorted().toList()
        );
        if (idemKey != null) {
            Optional<Expense> dup = expenseRepository.findByHouseholdIdAndCreatedByIdAndIdempotencyKey(hid, userId, idemKey);
            if (dup.isPresent()) {
                Expense existing = dup.get();
                if (!payloadHash.equals(existing.getPayloadHash())) {
                    throw new ConflictException("IDEMPOTENCY_CONFLICT", "Idempotency key already used with different expense details.");
                }
                List<ExpenseSplit> sp = splitRepository.findByExpenseIdWithMember(existing.getId());
                return toResponse(existing, sp, userId, loadAvatars(hid));
            }
        }

        HouseholdMember payerMember = memberRepository
                .findByHouseholdIdAndUserIdAndMembershipStatus(hid, paidById, MembershipStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("MEMBER_NOT_FOUND", "Selected payer is not an active member."));

        Map<UUID, HouseholdMember> activeMembersMap = new HashMap<>();
        for (HouseholdMember m : memberRepository.findActiveByHouseholdIdWithUser(hid)) {
            activeMembersMap.put(m.getUser().getId(), m);
        }
        for (ExpenseSplitRequestDTO p : request.getParticipants()) {
            if (!activeMembersMap.containsKey(p.getMemberId())) {
                throw new BadRequestException("INVALID_PARTICIPANT", "All participants must be active household members.");
            }
        }

        Map<UUID, BigDecimal> allocations = splitService.calculateAllocations(total, request.getSplitType(), request.getParticipants());
        Map<UUID, BigDecimal> pctMap = new HashMap<>();
        request.getParticipants().forEach(p -> pctMap.put(p.getMemberId(), p.getPercentage()));

        boolean needsPayerConfirm = !paidById.equals(userId);
        ExpenseStatus status = needsPayerConfirm ? ExpenseStatus.PENDING_PAYER_CONFIRMATION : ExpenseStatus.POSTED;

        Expense expense = expenseRepository.saveAndFlush(Expense.builder()
                .household(household)
                .createdBy(creatorMember.getUser())
                .paidBy(payerMember.getUser())
                .title(title)
                .description(desc)
                .category(category)
                .totalAmount(total)
                .currency(ExpenseConstants.CURRENCY_INR)
                .expenseDate(expDate)
                .splitType(request.getSplitType())
                .status(status)
                .idempotencyKey(idemKey)
                .payloadHash(payloadHash)
                .build());

        List<ExpenseSplit> savedSplits = saveSplits(expense, allocations, pctMap, activeMembersMap);
        recordRevision(expense, null, savedSplits, ExpenseRevisionAction.CREATED, creatorMember.getUser(), null, 1);

        if (status == ExpenseStatus.POSTED) {
            postExpenseLedger(expense, payerMember, savedSplits, 1);
            notifyExpensePosted(expense, savedSplits, userId, NotificationType.EXPENSE_ADDED);
        } else {
            eventPublisher.publishEvent(NotificationEvent.builder()
                    .recipientId(paidById)
                    .actorId(userId)
                    .type(NotificationType.EXPENSE_PAYER_CONFIRMATION_REQUESTED)
                    .category(NotificationCategory.EXPENSES)
                    .priority(NotificationPriority.HIGH)
                    .title("Confirm expense paid by you")
                    .message(creatorMember.getUser().getFullName() + " recorded " + formatInr(total) + " for " + title + " with you as payer.")
                    .referenceType(ExpenseConstants.REF_EXPENSE)
                    .referenceId(expense.getId())
                    .deduplicationKey("exp_payer_req:" + expense.getId())
                    .build());
        }

        realtimeService.publishExpenseEventAfterCommit(activeMembersMap.keySet(), "EXPENSE_CREATED", hid, expense.getId());
        return toResponse(expense, savedSplits, userId, loadAvatars(hid));
    }

    @Override
    @Transactional(readOnly = true)
    public ExpenseSummaryResponseDTO listExpenses(UUID userId, ExpenseFilterRequestDTO filter) {
        HouseholdMember me = memberRepository.findActiveByUserId(userId).orElse(null);
        if (me == null) {
            return ExpenseSummaryResponseDTO.builder()
                    .myNetBalance(BigDecimal.ZERO.setScale(2, RoundingMode.UNNECESSARY))
                    .householdSpendingThisMonth(BigDecimal.ZERO.setScale(2, RoundingMode.UNNECESSARY))
                    .myShareThisMonth(BigDecimal.ZERO.setScale(2, RoundingMode.UNNECESSARY))
                    .myPaidThisMonth(BigDecimal.ZERO.setScale(2, RoundingMode.UNNECESSARY))
                    .items(List.of())
                    .build();
        }
        UUID hid = me.getHousehold().getId();
        List<Expense> all = expenseRepository.findAllByHouseholdId(hid);
        Map<UUID, List<ExpenseSplit>> splitMap = loadSplitsMap(all);
        Map<UUID, String> avatars = loadAvatars(hid);

        YearMonth thisMonth = YearMonth.from(clock.instant().atZone(ZoneId.of(ExpenseConstants.DEFAULT_TIMEZONE)).toLocalDate());
        BigDecimal hhMonth = BigDecimal.ZERO;
        BigDecimal myShareMonth = BigDecimal.ZERO;
        BigDecimal myPaidMonth = BigDecimal.ZERO;
        for (Expense e : all) {
            if (e.getStatus() == ExpenseStatus.POSTED && YearMonth.from(e.getExpenseDate()).equals(thisMonth)) {
                hhMonth = hhMonth.add(e.getTotalAmount());
                if (e.getPaidBy().getId().equals(userId)) myPaidMonth = myPaidMonth.add(e.getTotalAmount());
                for (ExpenseSplit sp : splitMap.getOrDefault(e.getId(), List.of())) {
                    if (sp.getMember().getId().equals(userId)) {
                        myShareMonth = myShareMonth.add(sp.getShareAmount());
                    }
                }
            }
        }

        String search = filter != null && filter.getSearch() != null ? filter.getSearch().trim().toLowerCase(Locale.ROOT) : "";
        YearMonth monthFilter = null;
        if (filter != null && filter.getMonth() != null && !filter.getMonth().isBlank()) {
            try { monthFilter = YearMonth.parse(filter.getMonth().trim()); } catch (Exception ignored) {}
        }
        final YearMonth mf = monthFilter;

        List<ExpenseResponseDTO> filtered = all.stream()
                .filter(e -> {
                    List<ExpenseSplit> sp = splitMap.getOrDefault(e.getId(), List.of());
                    boolean isInvolved = e.getCreatedBy().getId().equals(userId)
                            || e.getPaidBy().getId().equals(userId)
                            || sp.stream().anyMatch(s -> s.getMember().getId().equals(userId));
                    if (filter != null && Boolean.TRUE.equals(filter.getMineOnly()) && !isInvolved) return false;
                    if (filter != null && !Boolean.TRUE.equals(filter.getIncludeReversed())
                            && (e.getStatus() == ExpenseStatus.REVERSED || e.getStatus() == ExpenseStatus.REJECTED)) {
                        return false;
                    }
                    if (!search.isEmpty() && !e.getTitle().toLowerCase(Locale.ROOT).contains(search)) return false;
                    if (mf != null && !YearMonth.from(e.getExpenseDate()).equals(mf)) return false;
                    if (filter != null && filter.getCategory() != null && e.getCategory() != filter.getCategory()) return false;
                    if (filter != null && filter.getMemberUserId() != null) {
                        UUID target = filter.getMemberUserId();
                        boolean has = e.getPaidBy().getId().equals(target) || sp.stream().anyMatch(s -> s.getMember().getId().equals(target));
                        if (!has) return false;
                    }
                    if (filter != null && filter.getFromDate() != null && e.getExpenseDate().isBefore(filter.getFromDate())) return false;
                    if (filter != null && filter.getToDate() != null && e.getExpenseDate().isAfter(filter.getToDate())) return false;
                    return true;
                })
                .map(e -> toResponse(e, splitMap.getOrDefault(e.getId(), List.of()), userId, avatars))
                .toList();

        int offset = decodeOffset(filter != null ? filter.getCursor() : null);
        int limit = filter != null && filter.getLimit() != null ? Math.min(Math.max(filter.getLimit(), 5), 50) : 25;
        int end = Math.min(offset + limit, filtered.size());
        List<ExpenseResponseDTO> page = offset < filtered.size() ? filtered.subList(offset, end) : List.of();
        boolean hasMore = end < filtered.size();
        String nextCursor = hasMore ? encodeOffset(end) : null;

        return ExpenseSummaryResponseDTO.builder()
                .myNetBalance(balanceService.getMemberNetBalance(hid, userId))
                .householdSpendingThisMonth(hhMonth.setScale(2, RoundingMode.HALF_UP))
                .myShareThisMonth(myShareMonth.setScale(2, RoundingMode.HALF_UP))
                .myPaidThisMonth(myPaidMonth.setScale(2, RoundingMode.HALF_UP))
                .pendingPayerApprovals(expenseRepository.countPendingPayerApprovalsForUser(hid, userId))
                .pendingSettlements(settlementRepository.countPendingForUser(hid, userId))
                .items(page)
                .nextCursor(nextCursor)
                .hasMore(hasMore)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public ExpenseDetailsResponseDTO getExpenseDetails(UUID userId, UUID expenseId) {
        Expense e = expenseRepository.findByIdWithUsers(expenseId)
                .orElseThrow(() -> new ExpenseNotFoundException("Expense not found."));
        UUID hid = e.getHousehold().getId();
        memberRepository.findByHouseholdIdAndUserIdAndMembershipStatus(hid, userId, MembershipStatus.ACTIVE)
                .orElseThrow(() -> new ForbiddenException("NOT_HOUSEHOLD_MEMBER", "You do not have access to this expense."));
        List<ExpenseSplit> splits = splitRepository.findByExpenseIdWithMember(expenseId);
        List<ExpenseDetailsResponseDTO.RevisionDTO> revs = revisionRepository.findByExpenseIdDesc(expenseId).stream()
                .map(r -> ExpenseDetailsResponseDTO.RevisionDTO.builder()
                        .id(r.getId())
                        .revisionNumber(r.getRevisionNumber())
                        .actionType(r.getActionType())
                        .changedByName(r.getChangedBy().getFullName())
                        .reason(r.getReason())
                        .previousSnapshot(r.getPreviousSnapshot())
                        .updatedSnapshot(r.getUpdatedSnapshot())
                        .createdAt(r.getCreatedAt())
                        .build())
                .toList();

        return ExpenseDetailsResponseDTO.builder()
                .expense(toResponse(e, splits, userId, loadAvatars(hid)))
                .revisions(revs)
                .build();
    }

    @Override
    @Transactional
    public ExpenseResponseDTO updateExpense(UUID userId, UUID expenseId, UpdateExpenseRequestDTO request) {
        Expense existing = expenseRepository.findByIdWithUsers(expenseId)
                .orElseThrow(() -> new ExpenseNotFoundException("Expense not found."));
        UUID hid = existing.getHousehold().getId();
        householdRepository.findByIdForUpdate(hid);
        Expense expense = expenseRepository.findByIdForUpdate(expenseId)
                .orElseThrow(() -> new ExpenseNotFoundException("Expense not found."));

        // Strict creator-only rule (admins do NOT override another member's financial records)
        if (!expense.getCreatedBy().getId().equals(userId)) {
            throw new ForbiddenException("CREATOR_REQUIRED", "Only the expense creator can edit this expense.");
        }
        if (expense.getStatus() == ExpenseStatus.REVERSED || expense.getStatus() == ExpenseStatus.REJECTED) {
            throw new BadRequestException("EXPENSE_CLOSED", "Reversed or rejected expenses cannot be edited.");
        }

        List<ExpenseSplit> prevSplits = splitRepository.findByExpenseIdWithMember(expenseId);
        Map<String, Object> prevSnapshot = buildSnapshot(expense, prevSplits);
        boolean wasPosted = expense.getStatus() == ExpenseStatus.POSTED;

        if (request.getTitle() != null) expense.setTitle(validator.requireClean(request.getTitle(), "Expense title", 160));
        if (request.getDescription() != null) expense.setDescription(validator.cleanOptional(request.getDescription(), 1000));
        if (request.getCategory() != null) expense.setCategory(request.getCategory());
        if (request.getExpenseDate() != null) expense.setExpenseDate(request.getExpenseDate());
        if (request.getTotalAmount() != null) {
            validator.validatePositiveAmount(request.getTotalAmount(), "Expense amount");
            expense.setTotalAmount(request.getTotalAmount().setScale(2, RoundingMode.HALF_UP));
        }
        if (request.getSplitType() != null) expense.setSplitType(request.getSplitType());

        UUID newPaidById = request.getPaidByUserId() != null ? request.getPaidByUserId() : expense.getPaidBy().getId();
        HouseholdMember payerMember = memberRepository
                .findByHouseholdIdAndUserIdAndMembershipStatus(hid, newPaidById, MembershipStatus.ACTIVE)
                .orElseThrow(() -> new BadRequestException("MEMBER_INACTIVE", "Selected payer must be an active member."));

        // Prevent silently creating obligations for former members
        Map<UUID, HouseholdMember> activeMap = new HashMap<>();
        memberRepository.findActiveByHouseholdIdWithUser(hid).forEach(m -> activeMap.put(m.getUser().getId(), m));
        List<ExpenseSplitRequestDTO> partReqs = request.getParticipants() != null
                ? request.getParticipants()
                : prevSplits.stream().map(s -> ExpenseSplitRequestDTO.builder()
                        .memberId(s.getMember().getId())
                        .amount(s.getShareAmount())
                        .percentage(s.getSharePercentage())
                        .build()).toList();
        for (ExpenseSplitRequestDTO p : partReqs) {
            if (!activeMap.containsKey(p.getMemberId())) {
                throw new BadRequestException("FORMER_MEMBER_PROTECTED",
                        "Cannot modify obligations for a member who has left the household.");
            }
        }

        boolean payerChangedToOther = !newPaidById.equals(userId) && !newPaidById.equals(expense.getPaidBy().getId());
        expense.setPaidBy(payerMember.getUser());
        if (payerChangedToOther) {
            expense.setStatus(ExpenseStatus.PENDING_PAYER_CONFIRMATION);
        }

        int nextRev = revisionRepository.findMaxRevisionNumber(expenseId) + 1;
        if (wasPosted) {
            txRepository.findTopBySourceTypeAndSourceIdOrderBySourceRevisionDesc(LedgerSourceType.EXPENSE, expenseId)
                    .ifPresent(origTx -> ledgerService.reverseTransaction(
                            hid, origTx.getId(), LedgerSourceType.EXPENSE_REVERSAL, expenseId, nextRev,
                            "exp_rev:" + expenseId + ":r" + nextRev));
        }

        Map<UUID, BigDecimal> allocations = splitService.calculateAllocations(expense.getTotalAmount(), expense.getSplitType(), partReqs);
        Map<UUID, BigDecimal> pctMap = new HashMap<>();
        partReqs.forEach(p -> pctMap.put(p.getMemberId(), p.getPercentage()));

        splitRepository.deleteByExpenseId(expenseId);
        splitRepository.flush();
        List<ExpenseSplit> newSplits = saveSplits(expense, allocations, pctMap, activeMap);
        expense = expenseRepository.saveAndFlush(expense);

        if (expense.getStatus() == ExpenseStatus.POSTED) {
            postExpenseLedger(expense, payerMember, newSplits, nextRev);
        }
        recordRevision(expense, prevSnapshot, newSplits, ExpenseRevisionAction.UPDATED,
                activeMap.get(userId).getUser(), validator.cleanOptional(request.getReason(), 500), nextRev);

        notifyExpensePosted(expense, newSplits, userId, NotificationType.EXPENSE_UPDATED);
        realtimeService.publishExpenseEventAfterCommit(activeMap.keySet(), "EXPENSE_UPDATED", hid, expenseId);
        return toResponse(expense, newSplits, userId, loadAvatars(hid));
    }

    @Override
    @Transactional
    public void reverseExpense(UUID userId, UUID expenseId, String reason) {
        Expense existing = expenseRepository.findByIdWithUsers(expenseId)
                .orElseThrow(() -> new ExpenseNotFoundException("Expense not found."));
        UUID hid = existing.getHousehold().getId();
        householdRepository.findByIdForUpdate(hid);
        Expense expense = expenseRepository.findByIdForUpdate(expenseId)
                .orElseThrow(() -> new ExpenseNotFoundException("Expense not found."));

        if (!expense.getCreatedBy().getId().equals(userId)) {
            throw new ForbiddenException("CREATOR_REQUIRED", "Only the expense creator can delete this expense.");
        }
        if (expense.getStatus() == ExpenseStatus.REVERSED) {
            return;
        }
        List<ExpenseSplit> splits = splitRepository.findByExpenseIdWithMember(expenseId);
        Map<String, Object> prevSnapshot = buildSnapshot(expense, splits);
        boolean wasPosted = expense.getStatus() == ExpenseStatus.POSTED;
        int nextRev = revisionRepository.findMaxRevisionNumber(expenseId) + 1;

        if (wasPosted) {
            txRepository.findTopBySourceTypeAndSourceIdOrderBySourceRevisionDesc(LedgerSourceType.EXPENSE, expenseId)
                    .ifPresent(origTx -> ledgerService.reverseTransaction(
                            hid, origTx.getId(), LedgerSourceType.EXPENSE_REVERSAL, expenseId, nextRev,
                            "exp_del_rev:" + expenseId + ":r" + nextRev));
        }

        expense.setStatus(ExpenseStatus.REVERSED);
        expense.setDeletedAt(clock.instant());
        expense = expenseRepository.saveAndFlush(expense);

        recordRevision(expense, prevSnapshot, splits, ExpenseRevisionAction.REVERSED,
                expense.getCreatedBy(), validator.cleanOptional(reason, 500), nextRev);

        notifyExpensePosted(expense, splits, userId, NotificationType.EXPENSE_REVERSED);
        List<UUID> members = memberRepository.findActiveByHouseholdIdWithUser(hid).stream()
                .map(m -> m.getUser().getId()).toList();
        realtimeService.publishExpenseEventAfterCommit(members, "EXPENSE_REVERSED", hid, expenseId);
    }

    @Override
    @Transactional
    public ExpenseResponseDTO confirmPayer(UUID userId, UUID expenseId) {
        Expense existing = expenseRepository.findByIdWithUsers(expenseId)
                .orElseThrow(() -> new ExpenseNotFoundException("Expense not found."));
        UUID hid = existing.getHousehold().getId();
        householdRepository.findByIdForUpdate(hid);
        Expense expense = expenseRepository.findByIdForUpdate(expenseId)
                .orElseThrow(() -> new ExpenseNotFoundException("Expense not found."));

        if (!expense.getPaidBy().getId().equals(userId)) {
            throw new ForbiddenException("PAYER_REQUIRED", "Only the designated payer can confirm this expense.");
        }
        if (expense.getStatus() != ExpenseStatus.PENDING_PAYER_CONFIRMATION) {
            List<ExpenseSplit> sp = splitRepository.findByExpenseIdWithMember(expenseId);
            return toResponse(expense, sp, userId, loadAvatars(hid));
        }
        HouseholdMember payerMember = memberRepository
                .findByHouseholdIdAndUserIdAndMembershipStatus(hid, userId, MembershipStatus.ACTIVE)
                .orElseThrow(() -> new BadRequestException("MEMBER_INACTIVE", "You are no longer active in this household."));

        List<ExpenseSplit> splits = splitRepository.findByExpenseIdWithMember(expenseId);
        Map<String, Object> prev = buildSnapshot(expense, splits);
        int nextRev = revisionRepository.findMaxRevisionNumber(expenseId) + 1;

        expense.setStatus(ExpenseStatus.POSTED);
        expense = expenseRepository.saveAndFlush(expense);
        postExpenseLedger(expense, payerMember, splits, nextRev);
        recordRevision(expense, prev, splits, ExpenseRevisionAction.PAYER_CONFIRMED, payerMember.getUser(), null, nextRev);

        eventPublisher.publishEvent(NotificationEvent.builder()
                .recipientId(expense.getCreatedBy().getId())
                .actorId(userId)
                .type(NotificationType.EXPENSE_PAYER_CONFIRMED)
                .category(NotificationCategory.EXPENSES)
                .priority(NotificationPriority.NORMAL)
                .title("Expense confirmed")
                .message(payerMember.getUser().getFullName() + " confirmed paying " + formatInr(expense.getTotalAmount()) + " for " + expense.getTitle() + ".")
                .referenceType(ExpenseConstants.REF_EXPENSE)
                .referenceId(expenseId)
                .deduplicationKey("exp_payer_ok:" + expenseId)
                .build());
        notifyExpensePosted(expense, splits, userId, NotificationType.EXPENSE_ADDED);

        List<UUID> members = memberRepository.findActiveByHouseholdIdWithUser(hid).stream()
                .map(m -> m.getUser().getId()).toList();
        realtimeService.publishExpenseEventAfterCommit(members, "EXPENSE_CONFIRMED", hid, expenseId);
        return toResponse(expense, splits, userId, loadAvatars(hid));
    }

    @Override
    @Transactional
    public ExpenseResponseDTO rejectPayer(UUID userId, UUID expenseId, String reason) {
        Expense existing = expenseRepository.findByIdWithUsers(expenseId)
                .orElseThrow(() -> new ExpenseNotFoundException("Expense not found."));
        UUID hid = existing.getHousehold().getId();
        householdRepository.findByIdForUpdate(hid);
        Expense expense = expenseRepository.findByIdForUpdate(expenseId)
                .orElseThrow(() -> new ExpenseNotFoundException("Expense not found."));

        if (!expense.getPaidBy().getId().equals(userId)) {
            throw new ForbiddenException("PAYER_REQUIRED", "Only the designated payer can reject this expense.");
        }
        if (expense.getStatus() != ExpenseStatus.PENDING_PAYER_CONFIRMATION) {
            throw new ConflictException("INVALID_STATE", "Expense is no longer awaiting payer confirmation.");
        }
        List<ExpenseSplit> splits = splitRepository.findByExpenseIdWithMember(expenseId);
        Map<String, Object> prev = buildSnapshot(expense, splits);
        int nextRev = revisionRepository.findMaxRevisionNumber(expenseId) + 1;

        expense.setStatus(ExpenseStatus.REJECTED);
        expense = expenseRepository.saveAndFlush(expense);
        recordRevision(expense, prev, splits, ExpenseRevisionAction.PAYER_REJECTED,
                expense.getPaidBy(), validator.cleanOptional(reason, 500), nextRev);

        eventPublisher.publishEvent(NotificationEvent.builder()
                .recipientId(expense.getCreatedBy().getId())
                .actorId(userId)
                .type(NotificationType.EXPENSE_PAYER_REJECTED)
                .category(NotificationCategory.EXPENSES)
                .priority(NotificationPriority.NORMAL)
                .title("Expense declined by payer")
                .message(expense.getPaidBy().getFullName() + " declined paying " + expense.getTitle() + ".")
                .referenceType(ExpenseConstants.REF_EXPENSE)
                .referenceId(expenseId)
                .deduplicationKey("exp_payer_rej:" + expenseId)
                .build());

        List<UUID> members = memberRepository.findActiveByHouseholdIdWithUser(hid).stream()
                .map(m -> m.getUser().getId()).toList();
        realtimeService.publishExpenseEventAfterCommit(members, "EXPENSE_REJECTED", hid, expenseId);
        return toResponse(expense, splits, userId, loadAvatars(hid));
    }

    private void postExpenseLedger(Expense expense, HouseholdMember payerMember, List<ExpenseSplit> splits, int revision) {
        List<LedgerService.EntrySpec> entries = new ArrayList<>();
        entries.add(new LedgerService.EntrySpec(
                payerMember.getUser().getId(), payerMember.getId(),
                expense.getTotalAmount(), LedgerEntryType.EXPENSE_PAID));
        for (ExpenseSplit sp : splits) {
            entries.add(new LedgerService.EntrySpec(
                    sp.getMember().getId(), sp.getMembership().getId(),
                    sp.getShareAmount().negate(), LedgerEntryType.EXPENSE_SHARE));
        }
        ledgerService.postBalancedTransaction(
                expense.getHousehold().getId(),
                LedgerSourceType.EXPENSE,
                expense.getId(),
                revision,
                null,
                "exp_post:" + expense.getId() + ":r" + revision,
                entries
        );
    }

    private List<ExpenseSplit> saveSplits(
            Expense expense,
            Map<UUID, BigDecimal> allocations,
            Map<UUID, BigDecimal> pctMap,
            Map<UUID, HouseholdMember> activeMap
    ) {
        List<ExpenseSplit> list = new ArrayList<>();
        for (Map.Entry<UUID, BigDecimal> e : allocations.entrySet()) {
            HouseholdMember m = activeMap.get(e.getKey());
            list.add(splitRepository.save(ExpenseSplit.builder()
                    .expense(expense)
                    .member(m.getUser())
                    .membership(m)
                    .shareAmount(e.getValue())
                    .sharePercentage(pctMap.get(e.getKey()))
                    .build()));
        }
        splitRepository.flush();
        return list;
    }

    private void recordRevision(
            Expense expense,
            Map<String, Object> prev,
            List<ExpenseSplit> splits,
            ExpenseRevisionAction action,
            com.flatsync.user.entity.User actor,
            String reason,
            int revNo
    ) {
        revisionRepository.save(ExpenseRevision.builder()
                .expense(expense)
                .revisionNumber(revNo)
                .previousSnapshot(prev)
                .updatedSnapshot(buildSnapshot(expense, splits))
                .actionType(action)
                .changedBy(actor)
                .reason(reason)
                .build());
    }

    private Map<String, Object> buildSnapshot(Expense e, List<ExpenseSplit> splits) {
        Map<String, Object> snap = new LinkedHashMap<>();
        snap.put("title", e.getTitle());
        snap.put("totalAmount", e.getTotalAmount().toPlainString());
        snap.put("category", e.getCategory().name());
        snap.put("splitType", e.getSplitType().name());
        snap.put("status", e.getStatus().name());
        snap.put("paidBy", e.getPaidBy().getFullName());
        snap.put("shares", splits.stream().map(s -> Map.of(
                "member", s.getMember().getFullName(),
                "amount", s.getShareAmount().toPlainString()
        )).toList());
        return snap;
    }

    private void notifyExpensePosted(Expense e, List<ExpenseSplit> splits, UUID actorId, NotificationType type) {
        Set<UUID> recipients = new HashSet<>();
        splits.forEach(s -> recipients.add(s.getMember().getId()));
        recipients.add(e.getPaidBy().getId());
        recipients.remove(actorId);
        for (UUID uid : recipients) {
            BigDecimal myShare = splits.stream()
                    .filter(s -> s.getMember().getId().equals(uid))
                    .map(ExpenseSplit::getShareAmount)
                    .findFirst().orElse(BigDecimal.ZERO);
            String title = switch (type) {
                case EXPENSE_UPDATED -> "Expense updated";
                case EXPENSE_REVERSED -> "Expense removed";
                default -> "New shared expense";
            };
            String msg = switch (type) {
                case EXPENSE_UPDATED -> e.getCreatedBy().getFullName() + " updated \"" + e.getTitle() + "\" (" + formatInr(e.getTotalAmount()) + ").";
                case EXPENSE_REVERSED -> e.getCreatedBy().getFullName() + " removed \"" + e.getTitle() + "\". Balances recalculated.";
                default -> e.getPaidBy().getFullName() + " added " + formatInr(e.getTotalAmount()) + " for " + e.getTitle()
                        + (myShare.compareTo(BigDecimal.ZERO) > 0 ? ". Your share is " + formatInr(myShare) + "." : ".");
            };
            eventPublisher.publishEvent(NotificationEvent.builder()
                    .recipientId(uid)
                    .actorId(actorId)
                    .type(type)
                    .category(NotificationCategory.EXPENSES)
                    .priority(NotificationPriority.NORMAL)
                    .title(title)
                    .message(msg)
                    .referenceType(ExpenseConstants.REF_EXPENSE)
                    .referenceId(e.getId())
                    .deduplicationKey("exp_notif:" + e.getId() + ":" + type.name() + ":v" + e.getVersion() + ":" + uid)
                    .build());
        }
    }

    private Map<UUID, List<ExpenseSplit>> loadSplitsMap(List<Expense> expenses) {
        Map<UUID, List<ExpenseSplit>> map = new HashMap<>();
        if (expenses.isEmpty()) return map;
        splitRepository.findByExpenseIdInWithMember(expenses.stream().map(Expense::getId).toList())
                .forEach(s -> map.computeIfAbsent(s.getExpense().getId(), k -> new ArrayList<>()).add(s));
        return map;
    }

    private Map<UUID, String> loadAvatars(UUID householdId) {
        List<UUID> uids = memberRepository.findActiveByHouseholdIdWithUser(householdId).stream()
                .map(m -> m.getUser().getId()).toList();
        Map<UUID, String> map = new HashMap<>();
        if (!uids.isEmpty()) {
            for (UserProfile p : userProfileRepository.findAllByUserIdInWithUser(uids)) {
                if (p.getProfileImageKey() != null && !p.getProfileImageKey().isBlank()) {
                    map.put(p.getUser().getId(), "/api/v1/files/avatars/" + p.getProfileImageKey());
                }
            }
        }
        return map;
    }

    private ExpenseResponseDTO toResponse(Expense e, List<ExpenseSplit> splits, UUID viewerId, Map<UUID, String> avatars) {
        BigDecimal myShare = splits.stream()
                .filter(s -> s.getMember().getId().equals(viewerId))
                .map(ExpenseSplit::getShareAmount)
                .findFirst().orElse(BigDecimal.ZERO.setScale(2, RoundingMode.UNNECESSARY));
        boolean paidByMe = e.getPaidBy().getId().equals(viewerId);
        BigDecimal myImpact = e.getStatus() == ExpenseStatus.POSTED
                ? (paidByMe ? e.getTotalAmount().subtract(myShare) : myShare.negate())
                : BigDecimal.ZERO.setScale(2, RoundingMode.UNNECESSARY);
        boolean isCreator = e.getCreatedBy().getId().equals(viewerId);
        boolean open = e.getStatus() == ExpenseStatus.POSTED || e.getStatus() == ExpenseStatus.PENDING_PAYER_CONFIRMATION;

        return ExpenseResponseDTO.builder()
                .id(e.getId())
                .householdId(e.getHousehold().getId())
                .title(e.getTitle())
                .description(e.getDescription())
                .category(e.getCategory())
                .categoryLabel(e.getCategory().getLabel())
                .categoryIcon(e.getCategory().getIcon())
                .totalAmount(e.getTotalAmount())
                .currency(e.getCurrency())
                .expenseDate(e.getExpenseDate())
                .splitType(e.getSplitType())
                .status(e.getStatus())
                .createdByUserId(e.getCreatedBy().getId())
                .createdByName(e.getCreatedBy().getFullName())
                .paidByUserId(e.getPaidBy().getId())
                .paidByName(e.getPaidBy().getFullName())
                .paidByAvatarUrl(avatars.get(e.getPaidBy().getId()))
                .paidByMe(paidByMe)
                .myShareAmount(myShare)
                .myNetImpact(myImpact.setScale(2, RoundingMode.HALF_UP))
                .participantCount(splits.size())
                .splits(splits.stream().map(s -> ExpenseSplitResponseDTO.builder()
                        .id(s.getId())
                        .memberId(s.getMember().getId())
                        .memberName(s.getMember().getFullName())
                        .memberAvatarUrl(avatars.get(s.getMember().getId()))
                        .shareAmount(s.getShareAmount())
                        .sharePercentage(s.getSharePercentage())
                        .build()).toList())
                .canEdit(isCreator && open)
                .canDelete(isCreator && open)
                .canConfirmPayer(paidByMe && e.getStatus() == ExpenseStatus.PENDING_PAYER_CONFIRMATION)
                .version(e.getVersion())
                .createdAt(e.getCreatedAt())
                .updatedAt(e.getUpdatedAt())
                .build();
    }

    private String formatInr(BigDecimal val) {
        NumberFormat nf = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));
        nf.setMaximumFractionDigits(val.stripTrailingZeros().scale() > 0 ? 2 : 0);
        nf.setMinimumFractionDigits(0);
        return nf.format(val);
    }

    private String encodeOffset(int offset) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(String.valueOf(offset).getBytes());
    }

    private int decodeOffset(String cursor) {
        if (cursor == null || cursor.isBlank()) return 0;
        try {
            return Math.max(0, Integer.parseInt(new String(Base64.getUrlDecoder().decode(cursor))));
        } catch (Exception ex) {
            return 0;
        }
    }
}
