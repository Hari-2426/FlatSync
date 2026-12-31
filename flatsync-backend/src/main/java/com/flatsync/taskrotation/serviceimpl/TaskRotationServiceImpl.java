package com.flatsync.taskrotation.serviceimpl;

import com.flatsync.household.entity.HouseholdMember;
import com.flatsync.household.enums.HouseholdRole;
import com.flatsync.household.enums.MembershipStatus;
import com.flatsync.household.repository.HouseholdMemberRepository;
import com.flatsync.notification.enums.NotificationCategory;
import com.flatsync.notification.enums.NotificationPriority;
import com.flatsync.notification.enums.NotificationType;
import com.flatsync.notification.event.NotificationEvent;
import com.flatsync.task.constants.TaskConstants;
import com.flatsync.task.entity.HouseholdTask;
import com.flatsync.task.entity.TaskAssignment;
import com.flatsync.task.enums.AssignmentStatus;
import com.flatsync.task.enums.AssignmentType;
import com.flatsync.task.enums.TaskActivityType;
import com.flatsync.task.enums.TaskStatus;
import com.flatsync.task.repository.HouseholdTaskRepository;
import com.flatsync.task.repository.TaskAssignmentRepository;
import com.flatsync.task.service.TaskActivityService;
import com.flatsync.task.service.TaskRealtimeService;
import com.flatsync.taskrotation.calculator.RoundRobinRotationCalculator;
import com.flatsync.taskrotation.constants.TaskRotationConstants;
import com.flatsync.taskrotation.entity.TaskReminder;
import com.flatsync.taskrotation.entity.TaskRotationMember;
import com.flatsync.taskrotation.entity.TaskSchedule;
import com.flatsync.taskrotation.enums.AssignmentMode;
import com.flatsync.taskrotation.enums.ReminderStatus;
import com.flatsync.taskrotation.enums.ReminderType;
import com.flatsync.taskrotation.enums.ScheduleStatus;
import com.flatsync.taskrotation.repository.TaskReminderRepository;
import com.flatsync.taskrotation.repository.TaskRotationMemberRepository;
import com.flatsync.taskrotation.repository.TaskScheduleRepository;
import com.flatsync.taskrotation.service.TaskRotationService;
import com.flatsync.taskswap.repository.TaskSwapRequestRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class TaskRotationServiceImpl implements TaskRotationService {

    private final TaskScheduleRepository scheduleRepository;
    private final TaskRotationMemberRepository rotationMemberRepository;
    private final HouseholdTaskRepository taskRepository;
    private final TaskAssignmentRepository assignmentRepository;
    private final TaskReminderRepository reminderRepository;
    private final HouseholdMemberRepository memberRepository;
    private final TaskSwapRequestRepository swapRepository;
    private final RoundRobinRotationCalculator calculator;
    private final TaskActivityService activityService;
    private final TaskRealtimeService realtimeService;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    @Override
    @Transactional
    public int generateDueOccurrences(Instant windowEnd) {
        List<UUID> scheduleIds = scheduleRepository.findDueActiveScheduleIds(windowEnd);
        int generated = 0;
        for (UUID sid : scheduleIds) {
            try {
                generated += generateForSchedule(sid, windowEnd);
            } catch (Exception ex) {
                log.warn("Recurring generation skipped for scheduleId={}: {}", sid, ex.getMessage());
            }
        }
        return generated;
    }

    @Override
    @Transactional
    public int generateForSchedule(UUID scheduleId, Instant windowEnd) {
        TaskSchedule schedule = scheduleRepository.findByIdForUpdate(scheduleId).orElse(null);
        if (schedule == null || schedule.getStatus() != ScheduleStatus.ACTIVE) {
            return 0;
        }
        if (schedule.getHousehold().getStatus() != com.flatsync.household.enums.HouseholdStatus.ACTIVE) {
            schedule.setStatus(ScheduleStatus.ENDED);
            scheduleRepository.save(schedule);
            return 0;
        }

        ZoneId zone = calculator.resolveZone(schedule.getTimezone());
        List<Integer> weeklyDays = calculator.parseDays(schedule.getRecurrenceDays());
        int created = 0;
        Instant now = clock.instant();

        // Guard loop against runaway schedules
        int guard = 0;
        while (schedule.getNextOccurrenceAt() != null
                && !schedule.getNextOccurrenceAt().isAfter(windowEnd)
                && guard < 31) {
            guard++;
            Instant occAt = schedule.getNextOccurrenceAt();
            LocalDate occDate = occAt.atZone(zone).toLocalDate();

            if (schedule.getEndDate() != null && occDate.isAfter(schedule.getEndDate())) {
                schedule.setStatus(ScheduleStatus.ENDED);
                schedule.setNextOccurrenceAt(null);
                break;
            }

            if (!taskRepository.existsByScheduleIdAndScheduledOccurrenceAt(schedule.getId(), occAt)) {
                try {
                    HouseholdTask task = taskRepository.saveAndFlush(HouseholdTask.builder()
                            .household(schedule.getHousehold())
                            .createdBy(schedule.getCreatedBy())
                            .title(schedule.getTitle())
                            .description(schedule.getDescription())
                            .category(schedule.getCategory())
                            .priority(schedule.getPriority())
                            .status(TaskStatus.PENDING)
                            .dueAt(occAt)
                            .schedule(schedule)
                            .scheduledOccurrenceAt(occAt)
                            .build());

                    HouseholdMember assignee = resolveAssigneeAndAdvanceCursor(schedule);
                    if (assignee != null) {
                        TaskAssignment ta = assignmentRepository.saveAndFlush(TaskAssignment.builder()
                                .task(task)
                                .membership(assignee)
                                .assignedBy(schedule.getCreatedBy())
                                .assignmentType(schedule.getAssignmentMode() == AssignmentMode.ROUND_ROBIN
                                        ? AssignmentType.ROTATION : AssignmentType.MANUAL)
                                .assignedAt(now)
                                .status(AssignmentStatus.ACTIVE)
                                .build());
                        scheduleRemindersForAssignment(task, assignee.getId());
                        eventPublisher.publishEvent(NotificationEvent.builder()
                                .recipientId(assignee.getUser().getId())
                                .actorId(schedule.getCreatedBy().getId())
                                .type(NotificationType.TASK_ASSIGNED)
                                .category(NotificationCategory.TASKS)
                                .priority(NotificationPriority.NORMAL)
                                .title("Recurring task assigned")
                                .message("You have been assigned " + task.getTitle() + ".")
                                .referenceType(TaskConstants.REF_TASK)
                                .referenceId(task.getId())
                                .deduplicationKey("task_occ_assign:" + ta.getId())
                                .build());
                    }

                    activityService.record(schedule.getHousehold().getId(), task.getId(),
                            schedule.getCreatedBy().getId(), TaskActivityType.TASK_CREATED,
                            Map.of("title", task.getTitle(),
                                    "assigneeName", assignee != null ? assignee.getUser().getFullName() : "Unassigned"));

                    created++;
                } catch (DataIntegrityViolationException dup) {
                    // Safe idempotency under concurrent scheduler workers
                    log.debug("Duplicate occurrence ignored scheduleId={} occAt={}", schedule.getId(), occAt);
                }
            }

            Instant nextOcc = calculator.computeNextOccurrence(
                    occAt,
                    schedule.getRecurrenceType(),
                    schedule.getRecurrenceInterval(),
                    schedule.getRecurrenceUnit(),
                    weeklyDays,
                    schedule.getTargetDayOfMonth(),
                    schedule.getLocalDueTime(),
                    schedule.getTimezone()
            );
            schedule.setLastGeneratedAt(now);
            schedule.setNextOccurrenceAt(nextOcc);
        }

        scheduleRepository.saveAndFlush(schedule);
        if (created > 0) {
            List<UUID> memberIds = memberRepository.findActiveByHouseholdIdWithUser(schedule.getHousehold().getId())
                    .stream().map(m -> m.getUser().getId()).toList();
            realtimeService.publishTaskEventAfterCommit(memberIds, "TASKS_GENERATED", schedule.getHousehold().getId(), null);
        }
        return created;
    }

    private HouseholdMember resolveAssigneeAndAdvanceCursor(TaskSchedule schedule) {
        if (schedule.getAssignmentMode() == AssignmentMode.UNASSIGNED) {
            return null;
        }
        if (schedule.getAssignmentMode() == AssignmentMode.FIXED_MEMBER) {
            HouseholdMember fm = schedule.getFixedMember();
            if (fm != null && fm.getMembershipStatus() == MembershipStatus.ACTIVE) {
                return fm;
            }
            return null;
        }
        List<TaskRotationMember> eligible = rotationMemberRepository.findByScheduleIdOrdered(schedule.getId()).stream()
                .filter(TaskRotationMember::isActive)
                .filter(r -> r.getMembership().getMembershipStatus() == MembershipStatus.ACTIVE)
                .toList();
        if (eligible.isEmpty()) {
            // Documented rule: create unassigned occurrence when no eligible members exist (zero-division safe)
            return null;
        }
        Optional<TaskRotationMember> picked = calculator.pickMemberAtCursor(eligible, schedule.getRotationCursor());
        schedule.setRotationCursor(calculator.nextCursor(schedule.getRotationCursor(), eligible.size()));
        return picked.map(TaskRotationMember::getMembership).orElse(null);
    }

    @Override
    @Transactional(readOnly = true)
    public String peekNextAssigneeName(TaskSchedule schedule) {
        if (schedule == null || schedule.getStatus() != ScheduleStatus.ACTIVE) {
            return null;
        }
        if (schedule.getAssignmentMode() == AssignmentMode.UNASSIGNED) {
            return "Unassigned";
        }
        if (schedule.getAssignmentMode() == AssignmentMode.FIXED_MEMBER) {
            HouseholdMember fm = schedule.getFixedMember();
            return (fm != null && fm.getMembershipStatus() == MembershipStatus.ACTIVE)
                    ? fm.getUser().getFullName() : "Unassigned";
        }
        List<TaskRotationMember> eligible = rotationMemberRepository.findByScheduleIdOrdered(schedule.getId()).stream()
                .filter(TaskRotationMember::isActive)
                .filter(r -> r.getMembership().getMembershipStatus() == MembershipStatus.ACTIVE)
                .toList();
        return calculator.pickMemberAtCursor(eligible, schedule.getRotationCursor())
                .map(r -> r.getMembership().getUser().getFullName())
                .orElse("Unassigned");
    }

    @Override
    @Transactional
    public void scheduleRemindersForAssignment(HouseholdTask task, UUID membershipId) {
        if (task.getDueAt() == null || membershipId == null) {
            return;
        }
        if (task.getStatus() == TaskStatus.COMPLETED || task.getStatus() == TaskStatus.CANCELLED) {
            return;
        }
        Instant now = clock.instant();
        Instant dueAt = task.getDueAt();
        Instant dueSoonAt = dueAt.minus(Duration.ofMinutes(TaskRotationConstants.DUE_SOON_MINUTES));
        HouseholdMember memberRef = memberRepository.getReferenceById(membershipId);

        if (dueSoonAt.isAfter(now)) {
            createReminderIfAbsent(task, memberRef, ReminderType.DUE_SOON, dueSoonAt, dueAt);
        }
        if (dueAt.isAfter(now)) {
            createReminderIfAbsent(task, memberRef, ReminderType.OVERDUE, dueAt, dueAt);
        }
    }

    private void createReminderIfAbsent(
            HouseholdTask task,
            HouseholdMember memberRef,
            ReminderType type,
            Instant scheduledAt,
            Instant dueAt
    ) {
        String key = task.getId() + ":" + memberRef.getId() + ":" + type.name() + ":" + dueAt.getEpochSecond();
        if (!reminderRepository.existsByDedupKey(key)) {
            reminderRepository.save(TaskReminder.builder()
                    .task(task)
                    .membership(memberRef)
                    .reminderType(type)
                    .dedupKey(key)
                    .scheduledAt(scheduledAt)
                    .status(ReminderStatus.PENDING)
                    .build());
        }
    }

    @Override
    @Transactional
    public void cancelRemindersForTask(UUID taskId) {
        reminderRepository.cancelPendingByTaskId(taskId, ReminderStatus.CANCELLED);
    }

    @Override
    @Transactional
    public int dispatchDueReminders(Instant now) {
        List<TaskReminder> due = reminderRepository.findDuePendingReminders(now);
        int sent = 0;
        for (TaskReminder r : due) {
            HouseholdTask task = r.getTask();
            HouseholdMember m = r.getMembership();
            if (task.getDeletedAt() != null
                    || task.getStatus() == TaskStatus.COMPLETED
                    || task.getStatus() == TaskStatus.CANCELLED
                    || m.getMembershipStatus() != MembershipStatus.ACTIVE
                    || task.getHousehold().getStatus() != com.flatsync.household.enums.HouseholdStatus.ACTIVE) {
                r.setStatus(ReminderStatus.CANCELLED);
                reminderRepository.save(r);
                continue;
            }
            // Verify member is still the active assignee
            Optional<TaskAssignment> active = assignmentRepository.findActiveByTaskIdWithUser(task.getId());
            if (active.isEmpty() || !active.get().getMembership().getId().equals(m.getId())) {
                r.setStatus(ReminderStatus.CANCELLED);
                reminderRepository.save(r);
                continue;
            }

            NotificationType type = r.getReminderType() == ReminderType.DUE_SOON
                    ? NotificationType.TASK_DUE_SOON : NotificationType.TASK_OVERDUE;
            String title = r.getReminderType() == ReminderType.DUE_SOON ? "Task due soon" : "Task overdue";
            String msg = r.getReminderType() == ReminderType.DUE_SOON
                    ? "Your task \"" + task.getTitle() + "\" is due in about one hour."
                    : "Your task \"" + task.getTitle() + "\" is now overdue.";

            eventPublisher.publishEvent(NotificationEvent.builder()
                    .recipientId(m.getUser().getId())
                    .type(type)
                    .category(NotificationCategory.TASKS)
                    .priority(r.getReminderType() == ReminderType.OVERDUE ? NotificationPriority.HIGH : NotificationPriority.NORMAL)
                    .title(title)
                    .message(msg)
                    .referenceType(TaskConstants.REF_TASK)
                    .referenceId(task.getId())
                    .deduplicationKey("task_rem:" + r.getDedupKey())
                    .build());

            r.setStatus(ReminderStatus.SENT);
            r.setSentAt(now);
            reminderRepository.save(r);
            sent++;
        }
        return sent;
    }

    @Override
    @Transactional
    public void handleMemberDeparted(UUID householdId, UUID membershipId, UUID userId, UUID actorId) {
        Instant now = clock.instant();

        // 1. Deactivate member in all rotations
        rotationMemberRepository.findByMembershipIdAndActiveTrue(membershipId).forEach(rm -> {
            rm.setActive(false);
            rotationMemberRepository.save(rm);
        });

        // 2. Cancel pending reminders & pending swaps involving departed member
        reminderRepository.cancelPendingByMembershipId(membershipId);
        swapRepository.cancelPendingForUser(householdId, userId, now);

        // 3. Reassign or unassign their active incomplete tasks
        List<TaskAssignment> openAssignments = assignmentRepository.findActiveIncompleteByMembershipId(membershipId);
        int unresolvedCount = 0;
        for (TaskAssignment a : openAssignments) {
            a.setStatus(AssignmentStatus.ENDED);
            a.setEndedAt(now);
            assignmentRepository.saveAndFlush(a);

            HouseholdTask task = a.getTask();
            HouseholdMember replacement = null;
            if (task.getSchedule() != null && task.getSchedule().getAssignmentMode() == AssignmentMode.ROUND_ROBIN) {
                TaskSchedule lockedSchedule = scheduleRepository.findByIdForUpdate(task.getSchedule().getId()).orElse(null);
                if (lockedSchedule != null) {
                    replacement = resolveAssigneeAndAdvanceCursor(lockedSchedule);
                    scheduleRepository.save(lockedSchedule);
                }
            }
            if (replacement != null) {
                assignmentRepository.saveAndFlush(TaskAssignment.builder()
                        .task(task)
                        .membership(replacement)
                        .assignedBy(null)
                        .assignmentType(AssignmentType.REASSIGNED)
                        .assignedAt(now)
                        .status(AssignmentStatus.ACTIVE)
                        .build());
                scheduleRemindersForAssignment(task, replacement.getId());
            } else {
                unresolvedCount++;
            }
            activityService.record(householdId, task.getId(), actorId, TaskActivityType.MEMBER_DEPARTED_REASSIGNED,
                    Map.of("title", task.getTitle(),
                            "assigneeName", replacement != null ? replacement.getUser().getFullName() : "Unassigned"));
        }

        // Notify admin if any tasks became unassigned
        if (unresolvedCount > 0) {
            int count = unresolvedCount;
            memberRepository.findByHouseholdIdAndRoleAndMembershipStatus(householdId, HouseholdRole.ADMIN, MembershipStatus.ACTIVE)
                    .ifPresent(admin -> eventPublisher.publishEvent(NotificationEvent.builder()
                            .recipientId(admin.getUser().getId())
                            .type(NotificationType.TASK_ROTATION_UPDATED)
                            .category(NotificationCategory.TASKS)
                            .priority(NotificationPriority.NORMAL)
                            .title("Unassigned tasks need review")
                            .message(count + " pending task" + (count == 1 ? "" : "s") + " became unassigned after a member left.")
                            .referenceType(TaskConstants.REF_TASK)
                            .deduplicationKey("hh_depart_tasks:" + membershipId)
                            .build()));
        }

        List<UUID> remaining = memberRepository.findActiveByHouseholdIdWithUser(householdId).stream()
                .map(m -> m.getUser().getId()).toList();
        realtimeService.publishTaskEventAfterCommit(remaining, "MEMBER_DEPARTED", householdId, null);
    }

    @Override
    @Transactional
    public void handleHouseholdArchived(UUID householdId) {
        Instant now = clock.instant();
        scheduleRepository.findByHouseholdIdAndStatus(householdId, ScheduleStatus.ACTIVE).forEach(s -> {
            s.setStatus(ScheduleStatus.ENDED);
            s.setNextOccurrenceAt(null);
            scheduleRepository.save(s);
        });
        scheduleRepository.findByHouseholdIdAndStatus(householdId, ScheduleStatus.PAUSED).forEach(s -> {
            s.setStatus(ScheduleStatus.ENDED);
            s.setNextOccurrenceAt(null);
            scheduleRepository.save(s);
        });
        reminderRepository.cancelPendingByHouseholdId(householdId);
        swapRepository.cancelAllPendingForHousehold(householdId, now);
    }
}
