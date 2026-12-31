package com.flatsync.task.serviceimpl;

import com.flatsync.exception.BadRequestException;
import com.flatsync.exception.ForbiddenException;
import com.flatsync.exception.ResourceNotFoundException;
import com.flatsync.household.entity.Household;
import com.flatsync.household.entity.HouseholdMember;
import com.flatsync.household.enums.HouseholdRole;
import com.flatsync.household.enums.MembershipStatus;
import com.flatsync.household.repository.HouseholdMemberRepository;
import com.flatsync.notification.enums.NotificationCategory;
import com.flatsync.notification.enums.NotificationPriority;
import com.flatsync.notification.enums.NotificationType;
import com.flatsync.notification.event.NotificationEvent;
import com.flatsync.profile.entity.UserProfile;
import com.flatsync.profile.repository.UserProfileRepository;
import com.flatsync.task.constants.TaskConstants;
import com.flatsync.task.entity.HouseholdTask;
import com.flatsync.task.entity.TaskAssignment;
import com.flatsync.task.enums.AssignmentStatus;
import com.flatsync.task.enums.AssignmentType;
import com.flatsync.task.enums.TaskActivityType;
import com.flatsync.task.enums.TaskCategory;
import com.flatsync.task.enums.TaskPriority;
import com.flatsync.task.enums.TaskStatus;
import com.flatsync.task.exception.TaskNotFoundException;
import com.flatsync.task.mapper.TaskMapper;
import com.flatsync.task.repository.HouseholdTaskRepository;
import com.flatsync.task.repository.TaskAssignmentRepository;
import com.flatsync.task.requestdtos.CreateTaskRequestDTO;
import com.flatsync.task.requestdtos.TaskFilterRequestDTO;
import com.flatsync.task.requestdtos.UpdateTaskRequestDTO;
import com.flatsync.task.responsedtos.TaskDetailsResponseDTO;
import com.flatsync.task.responsedtos.TaskPageResponseDTO;
import com.flatsync.task.responsedtos.TaskResponseDTO;
import com.flatsync.task.responsedtos.TaskSummaryResponseDTO;
import com.flatsync.task.service.TaskActivityService;
import com.flatsync.task.service.TaskRealtimeService;
import com.flatsync.task.service.TaskService;
import com.flatsync.task.validator.TaskValidator;
import com.flatsync.taskrotation.calculator.RoundRobinRotationCalculator;
import com.flatsync.taskrotation.entity.TaskRotationMember;
import com.flatsync.taskrotation.entity.TaskSchedule;
import com.flatsync.taskrotation.enums.AssignmentMode;
import com.flatsync.taskrotation.enums.ScheduleStatus;
import com.flatsync.taskrotation.repository.TaskRotationMemberRepository;
import com.flatsync.taskrotation.repository.TaskScheduleRepository;
import com.flatsync.taskrotation.requestdtos.CreateTaskScheduleRequestDTO;
import com.flatsync.taskrotation.responsedtos.TaskScheduleResponseDTO;
import com.flatsync.taskrotation.service.TaskRotationService;
import com.flatsync.taskrotation.service.TaskScheduleService;
import com.flatsync.taskswap.enums.TaskSwapStatus;
import com.flatsync.taskswap.repository.TaskSwapRequestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TaskServiceImpl implements TaskService {

    private final HouseholdTaskRepository taskRepository;
    private final TaskAssignmentRepository assignmentRepository;
    private final HouseholdMemberRepository memberRepository;
    private final TaskScheduleRepository scheduleRepository;
    private final TaskRotationMemberRepository rotationMemberRepository;
    private final TaskSwapRequestRepository swapRepository;
    private final UserProfileRepository userProfileRepository;
    private final TaskActivityService activityService;
    private final TaskRotationService rotationService;
    private final TaskScheduleService scheduleService;
    private final TaskRealtimeService realtimeService;
    private final RoundRobinRotationCalculator calculator;
    private final TaskValidator validator;
    private final TaskMapper mapper;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    @Override
    @Transactional
    public TaskResponseDTO createTask(UUID userId, CreateTaskRequestDTO request) {
        HouseholdMember myMember = memberRepository.findActiveByUserId(userId)
                .orElseThrow(() -> new BadRequestException("NO_ACTIVE_HOUSEHOLD", "Create or join a household before adding tasks."));
        Household household = myMember.getHousehold();
        boolean isAdmin = myMember.getRole() == HouseholdRole.ADMIN;

        String title = validator.requireClean(request.getTitle(), "Task title", 160);
        String desc = validator.cleanOptional(request.getDescription(), 1000);
        TaskCategory category = request.getCategory() != null ? request.getCategory() : TaskCategory.OTHER;
        TaskPriority priority = request.getPriority() != null ? request.getPriority() : TaskPriority.MEDIUM;
        String choice = request.getAssignmentChoice() != null ? request.getAssignmentChoice().trim().toUpperCase(Locale.ROOT) : "SELF";

        // Recurring task OR automatic rotation creates a persistent TaskSchedule and materializes the rolling window
        if (request.getRecurrenceType() != null || "ROTATION".equals(choice)) {
            if (request.getRecurrenceType() == null) {
                throw new BadRequestException("RECURRENCE_REQUIRED", "Select a recurring frequency for automatic rotation.");
            }
            AssignmentMode mode;
            UUID fixedUid = null;
            if ("ROTATION".equals(choice)) {
                mode = AssignmentMode.ROUND_ROBIN;
            } else if ("UNASSIGNED".equals(choice)) {
                mode = AssignmentMode.UNASSIGNED;
            } else if ("MEMBER".equals(choice) && request.getAssigneeUserId() != null) {
                mode = AssignmentMode.FIXED_MEMBER;
                fixedUid = request.getAssigneeUserId();
            } else {
                mode = AssignmentMode.FIXED_MEMBER;
                fixedUid = userId;
            }
            String tz = (request.getTimezone() != null && !request.getTimezone().isBlank())
                    ? request.getTimezone() : TaskConstants.DEFAULT_TIMEZONE;
            ZoneId zone = calculator.resolveZone(tz);
            LocalDate startDate = request.getStartDate() != null
                    ? request.getStartDate()
                    : (request.getDueAt() != null ? request.getDueAt().atZone(zone).toLocalDate() : clock.instant().atZone(zone).toLocalDate());
            LocalTime dueTime = request.getLocalDueTime() != null
                    ? request.getLocalDueTime()
                    : (request.getDueAt() != null ? request.getDueAt().atZone(zone).toLocalTime().withSecond(0).withNano(0) : LocalTime.of(20, 0));

            TaskScheduleResponseDTO sched = scheduleService.createSchedule(userId, CreateTaskScheduleRequestDTO.builder()
                    .title(title)
                    .description(desc)
                    .category(category)
                    .priority(priority)
                    .recurrenceType(request.getRecurrenceType())
                    .recurrenceInterval(request.getRecurrenceInterval() != null ? request.getRecurrenceInterval() : 1)
                    .recurrenceUnit(request.getRecurrenceUnit())
                    .recurrenceDays(request.getRecurrenceDays())
                    .targetDayOfMonth(request.getTargetDayOfMonth())
                    .localDueTime(dueTime)
                    .timezone(tz)
                    .startDate(startDate)
                    .endDate(request.getEndDate())
                    .assignmentMode(mode)
                    .fixedMemberUserId(fixedUid)
                    .rotationMemberUserIds(request.getRotationMemberUserIds())
                    .startingMemberUserId(request.getStartingMemberUserId())
                    .skipUnavailable(request.getSkipUnavailable())
                    .build());

            // Return the first generated occurrence for this schedule if materialized
            List<HouseholdTask> occs = taskRepository.findAllByHouseholdId(household.getId()).stream()
                    .filter(t -> t.getSchedule() != null && t.getSchedule().getId().equals(sched.getId()))
                    .toList();
            if (!occs.isEmpty()) {
                HouseholdTask first = occs.get(0);
                return toResponse(first, assignmentRepository.findActiveByTaskIdWithUser(first.getId()).orElse(null), userId, clock.instant());
            }
            return TaskResponseDTO.builder()
                    .householdId(household.getId())
                    .title(title)
                    .description(desc)
                    .category(category)
                    .categoryLabel(category.getLabel())
                    .categoryIcon(category.getIcon())
                    .priority(priority)
                    .status(TaskStatus.PENDING)
                    .scheduleId(sched.getId())
                    .recurrenceType(sched.getRecurrenceType())
                    .recurring(true)
                    .dueAt(sched.getNextOccurrenceAt())
                    .build();
        }

        // One-off task
        HouseholdMember assigneeMember = null;
        AssignmentType assignType = null;
        if ("SELF".equals(choice)) {
            assigneeMember = myMember;
            assignType = AssignmentType.SELF_ASSIGNED;
        } else if ("MEMBER".equals(choice) && request.getAssigneeUserId() != null) {
            if (!request.getAssigneeUserId().equals(userId) && !isAdmin) {
                throw new ForbiddenException("ADMIN_REQUIRED", "Only the household admin can assign tasks to other members.");
            }
            assigneeMember = memberRepository.findByHouseholdIdAndUserIdAndMembershipStatus(
                    household.getId(), request.getAssigneeUserId(), MembershipStatus.ACTIVE)
                    .orElseThrow(() -> new ResourceNotFoundException("MEMBER_NOT_FOUND", "Selected member is not active in this household."));
            assignType = request.getAssigneeUserId().equals(userId) ? AssignmentType.SELF_ASSIGNED : AssignmentType.MANUAL;
        }

        Instant now = clock.instant();
        Instant dueAt = request.getDueAt() != null
                ? request.getDueAt()
                : ZonedDateTime.of(now.atZone(ZoneId.of(TaskConstants.DEFAULT_TIMEZONE)).toLocalDate(),
                LocalTime.of(20, 0), ZoneId.of(TaskConstants.DEFAULT_TIMEZONE)).toInstant();

        HouseholdTask task = taskRepository.saveAndFlush(HouseholdTask.builder()
                .household(household)
                .createdBy(myMember.getUser())
                .title(title)
                .description(desc)
                .category(category)
                .priority(priority)
                .status(TaskStatus.PENDING)
                .dueAt(dueAt)
                .build());

        TaskAssignment assignment = null;
        if (assigneeMember != null) {
            assignment = assignmentRepository.saveAndFlush(TaskAssignment.builder()
                    .task(task)
                    .membership(assigneeMember)
                    .assignedBy(myMember.getUser())
                    .assignmentType(assignType)
                    .assignedAt(now)
                    .status(AssignmentStatus.ACTIVE)
                    .build());
            rotationService.scheduleRemindersForAssignment(task, assigneeMember.getId());

            if (!assigneeMember.getUser().getId().equals(userId)) {
                eventPublisher.publishEvent(NotificationEvent.builder()
                        .recipientId(assigneeMember.getUser().getId())
                        .actorId(userId)
                        .type(NotificationType.TASK_ASSIGNED)
                        .category(NotificationCategory.TASKS)
                        .priority(NotificationPriority.NORMAL)
                        .title("New task assigned")
                        .message("You have been assigned " + title + ".")
                        .referenceType(TaskConstants.REF_TASK)
                        .referenceId(task.getId())
                        .deduplicationKey("task_new_assign:" + assignment.getId())
                        .build());
            }
        }

        activityService.record(household.getId(), task.getId(), userId, TaskActivityType.TASK_CREATED,
                Map.of("title", title, "assigneeName", assigneeMember != null ? assigneeMember.getUser().getFullName() : "Unassigned"));

        realtimeService.publishTaskEventAfterCommit(activeMemberUserIds(household.getId()), "TASK_CREATED", household.getId(), task.getId());
        return toResponse(task, assignment, userId, now);
    }

    @Override
    @Transactional(readOnly = true)
    public TaskPageResponseDTO listTasks(UUID userId, TaskFilterRequestDTO filter) {
        HouseholdMember myMember = memberRepository.findActiveByUserId(userId).orElse(null);
        if (myMember == null) {
            return TaskPageResponseDTO.builder()
                    .items(List.of())
                    .totalCount(0)
                    .summary(TaskSummaryResponseDTO.builder().build())
                    .build();
        }
        UUID hid = myMember.getHousehold().getId();
        Instant now = clock.instant();
        List<HouseholdTask> all = taskRepository.findAllByHouseholdId(hid);
        Map<UUID, TaskAssignment> assignMap = loadAssignmentsMap(all);
        Map<UUID, String> avatars = loadAvatarsForHousehold(hid);
        Set<UUID> pendingSwapTaskIds = loadPendingSwapTaskIds(hid);

        String scope = filter != null && filter.getScope() != null ? filter.getScope().toUpperCase(Locale.ROOT) : "MINE";
        String search = filter != null && filter.getSearch() != null ? filter.getSearch().trim().toLowerCase(Locale.ROOT) : "";

        List<TaskResponseDTO> filtered = all.stream()
                .map(t -> mapper.toDTO(t, assignMap.get(t.getId()), userId, avatars, pendingSwapTaskIds.contains(t.getId()), now))
                .filter(dto -> {
                    if ("MINE".equals(scope) && !dto.isAssignedToMe()) return false;
                    if ("UNASSIGNED".equals(scope) && dto.getAssigneeUserId() != null) return false;
                    if (filter != null) {
                        if (filter.getStatus() != null && dto.getStatus() != filter.getStatus()) return false;
                        if (filter.getCategory() != null && dto.getCategory() != filter.getCategory()) return false;
                        if (filter.getPriority() != null && dto.getPriority() != filter.getPriority()) return false;
                        if (filter.getAssigneeUserId() != null && !filter.getAssigneeUserId().equals(dto.getAssigneeUserId())) return false;
                        if (Boolean.TRUE.equals(filter.getOverdueOnly()) && !dto.isOverdue()) return false;
                        if (!search.isEmpty() && !dto.getTitle().toLowerCase(Locale.ROOT).contains(search)
                                && (dto.getDescription() == null || !dto.getDescription().toLowerCase(Locale.ROOT).contains(search))) {
                            return false;
                        }
                    }
                    return true;
                })
                .sorted(buildComparator(filter != null ? filter.getSort() : null))
                .toList();

        TaskSummaryResponseDTO summary = computeSummary(all, assignMap, userId, hid, now);
        return TaskPageResponseDTO.builder()
                .items(filtered)
                .totalCount(filtered.size())
                .summary(summary)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public TaskDetailsResponseDTO getTaskDetails(UUID userId, UUID taskId) {
        HouseholdTask t = taskRepository.findByIdWithDetails(taskId)
                .orElseThrow(() -> new TaskNotFoundException("Task not found."));
        UUID hid = t.getHousehold().getId();
        HouseholdMember myMember = memberRepository.findByHouseholdIdAndUserIdAndMembershipStatus(hid, userId, MembershipStatus.ACTIVE)
                .orElseThrow(() -> new ForbiddenException("NOT_HOUSEHOLD_MEMBER", "You do not have access to this task."));
        boolean isAdmin = myMember.getRole() == HouseholdRole.ADMIN;
        Instant now = clock.instant();
        TaskAssignment active = assignmentRepository.findActiveByTaskIdWithUser(taskId).orElse(null);
        TaskResponseDTO dto = toResponse(t, active, userId, now);

        boolean open = t.getStatus() == TaskStatus.PENDING || t.getStatus() == TaskStatus.IN_PROGRESS;
        boolean assignedToMe = active != null && active.getMembership().getUser().getId().equals(userId);
        boolean isCreator = t.getCreatedBy().getId().equals(userId);

        String recSummary = null;
        String nextAssignee = null;
        if (t.getSchedule() != null) {
            TaskSchedule s = t.getSchedule();
            recSummary = calculator.formatFrequencyLabel(
                    s.getRecurrenceType(), s.getRecurrenceInterval(), s.getRecurrenceUnit(),
                    calculator.parseDays(s.getRecurrenceDays()), s.getTargetDayOfMonth(), s.getLocalDueTime());
            nextAssignee = rotationService.peekNextAssigneeName(s);
        }

        return TaskDetailsResponseDTO.builder()
                .task(dto)
                .nextRotationAssigneeName(nextAssignee)
                .recurrenceSummary(recSummary)
                .canComplete(open && (assignedToMe || isAdmin))
                .canReopen(t.getStatus() == TaskStatus.COMPLETED && (assignedToMe || isAdmin))
                .canEdit(t.getStatus() != TaskStatus.CANCELLED && (isAdmin || (isCreator && open)))
                .canAssign(open && isAdmin)
                .canClaim(open && active == null)
                .canRequestSwap(open && assignedToMe && !dto.isHasPendingSwap())
                .canDelete(isAdmin || (isCreator && open))
                .activities(activityService.getTaskActivities(userId, taskId, 20))
                .build();
    }

    @Override
    @Transactional
    public TaskResponseDTO updateTask(UUID userId, UUID taskId, UpdateTaskRequestDTO request) {
        HouseholdTask task = taskRepository.findByIdForUpdate(taskId)
                .orElseThrow(() -> new TaskNotFoundException("Task not found."));
        UUID hid = task.getHousehold().getId();
        HouseholdMember myMember = memberRepository.findByHouseholdIdAndUserIdAndMembershipStatus(hid, userId, MembershipStatus.ACTIVE)
                .orElseThrow(() -> new ForbiddenException("NOT_HOUSEHOLD_MEMBER", "You do not have access to this task."));
        boolean isAdmin = myMember.getRole() == HouseholdRole.ADMIN;
        if (!isAdmin && !task.getCreatedBy().getId().equals(userId)) {
            throw new ForbiddenException("FORBIDDEN", "Only the household admin or task creator can edit this task.");
        }
        if (task.getStatus() == TaskStatus.CANCELLED) {
            throw new BadRequestException("TASK_CANCELLED", "Cancelled tasks cannot be edited.");
        }

        Instant oldDue = task.getDueAt();
        if (request.getTitle() != null) task.setTitle(validator.requireClean(request.getTitle(), "Task title", 160));
        if (request.getDescription() != null) task.setDescription(validator.cleanOptional(request.getDescription(), 1000));
        if (request.getCategory() != null) task.setCategory(request.getCategory());
        if (request.getPriority() != null) task.setPriority(request.getPriority());
        if (request.getDueAt() != null) task.setDueAt(request.getDueAt());

        task = taskRepository.saveAndFlush(task);

        TaskAssignment active = assignmentRepository.findActiveByTaskIdWithUser(taskId).orElse(null);
        if (request.getDueAt() != null && !request.getDueAt().equals(oldDue) && active != null
                && (task.getStatus() == TaskStatus.PENDING || task.getStatus() == TaskStatus.IN_PROGRESS)) {
            rotationService.cancelRemindersForTask(taskId);
            rotationService.scheduleRemindersForAssignment(task, active.getMembership().getId());
        }

        // Propagate edits to schedule and future incomplete occurrences when requested
        if ("THIS_AND_FUTURE".equalsIgnoreCase(request.getEditScope()) && task.getSchedule() != null && isAdmin) {
            TaskSchedule s = task.getSchedule();
            if (request.getTitle() != null) s.setTitle(task.getTitle());
            if (request.getDescription() != null) s.setDescription(task.getDescription());
            if (request.getCategory() != null) s.setCategory(task.getCategory());
            if (request.getPriority() != null) s.setPriority(task.getPriority());
            scheduleRepository.save(s);

            Instant fromOcc = task.getScheduledOccurrenceAt() != null ? task.getScheduledOccurrenceAt() : clock.instant();
            final String updatedTitle = task.getTitle();
            final String updatedDesc = task.getDescription();
            final TaskCategory updatedCat = task.getCategory();
            final TaskPriority updatedPri = task.getPriority();
            taskRepository.findFutureOccurrencesForSchedule(
                    s.getId(), List.of(TaskStatus.PENDING, TaskStatus.IN_PROGRESS), fromOcc
            ).forEach(ft -> {
                if (!ft.getId().equals(taskId)) {
                    ft.setTitle(updatedTitle);
                    ft.setDescription(updatedDesc);
                    ft.setCategory(updatedCat);
                    ft.setPriority(updatedPri);
                    taskRepository.save(ft);
                }
            });
        }

        activityService.record(hid, taskId, userId, TaskActivityType.TASK_UPDATED, Map.of("title", task.getTitle()));
        if (active != null && !active.getMembership().getUser().getId().equals(userId)) {
            eventPublisher.publishEvent(NotificationEvent.builder()
                    .recipientId(active.getMembership().getUser().getId())
                    .actorId(userId)
                    .type(NotificationType.TASK_UPDATED)
                    .category(NotificationCategory.TASKS)
                    .priority(NotificationPriority.LOW)
                    .title("Task updated")
                    .message(task.getTitle() + " was updated.")
                    .referenceType(TaskConstants.REF_TASK)
                    .referenceId(taskId)
                    .deduplicationKey("task_upd:" + taskId + ":v" + task.getVersion())
                    .build());
        }
        realtimeService.publishTaskEventAfterCommit(activeMemberUserIds(hid), "TASK_UPDATED", hid, taskId);
        return toResponse(task, active, userId, clock.instant());
    }

    @Override
    @Transactional
    public void deleteTask(UUID userId, UUID taskId, String scope) {
        HouseholdTask task = taskRepository.findByIdForUpdate(taskId)
                .orElseThrow(() -> new TaskNotFoundException("Task not found."));
        UUID hid = task.getHousehold().getId();
        HouseholdMember myMember = memberRepository.findByHouseholdIdAndUserIdAndMembershipStatus(hid, userId, MembershipStatus.ACTIVE)
                .orElseThrow(() -> new ForbiddenException("NOT_HOUSEHOLD_MEMBER", "You do not have access to this task."));
        boolean isAdmin = myMember.getRole() == HouseholdRole.ADMIN;
        if (!isAdmin && !task.getCreatedBy().getId().equals(userId)) {
            throw new ForbiddenException("FORBIDDEN", "Only the household admin or task creator can delete this task.");
        }

        Instant now = clock.instant();
        TaskAssignment active = assignmentRepository.findActiveByTaskIdWithUser(taskId).orElse(null);

        task.setStatus(TaskStatus.CANCELLED);
        task.setDeletedAt(now);
        taskRepository.saveAndFlush(task);
        rotationService.cancelRemindersForTask(taskId);

        if ("THIS_AND_FUTURE".equalsIgnoreCase(scope) && task.getSchedule() != null && isAdmin) {
            TaskSchedule s = task.getSchedule();
            s.setStatus(ScheduleStatus.ENDED);
            s.setNextOccurrenceAt(null);
            scheduleRepository.save(s);

            Instant fromOcc = task.getScheduledOccurrenceAt() != null ? task.getScheduledOccurrenceAt() : now;
            taskRepository.findFutureOccurrencesForSchedule(
                    s.getId(), List.of(TaskStatus.PENDING, TaskStatus.IN_PROGRESS), fromOcc
            ).forEach(ft -> {
                ft.setStatus(TaskStatus.CANCELLED);
                ft.setDeletedAt(now);
                taskRepository.save(ft);
                rotationService.cancelRemindersForTask(ft.getId());
            });
        }

        swapRepository.findByHouseholdIdAndStatus(hid, TaskSwapStatus.PENDING).stream()
                .filter(sw -> sw.getOfferedTask().getId().equals(taskId) || sw.getRequestedTask().getId().equals(taskId))
                .forEach(sw -> {
                    sw.setStatus(TaskSwapStatus.CANCELLED);
                    sw.setRespondedAt(now);
                    swapRepository.save(sw);
                });

        activityService.record(hid, taskId, userId, TaskActivityType.TASK_CANCELLED, Map.of("title", task.getTitle()));
        if (active != null && !active.getMembership().getUser().getId().equals(userId)) {
            eventPublisher.publishEvent(NotificationEvent.builder()
                    .recipientId(active.getMembership().getUser().getId())
                    .actorId(userId)
                    .type(NotificationType.TASK_CANCELLED)
                    .category(NotificationCategory.TASKS)
                    .priority(NotificationPriority.LOW)
                    .title("Task cancelled")
                    .message(task.getTitle() + " was cancelled.")
                    .referenceType(TaskConstants.REF_TASK)
                    .referenceId(taskId)
                    .deduplicationKey("task_cancel:" + taskId)
                    .build());
        }
        realtimeService.publishTaskEventAfterCommit(activeMemberUserIds(hid), "TASK_DELETED", hid, taskId);
    }

    @Override
    @Transactional
    public TaskResponseDTO startTask(UUID userId, UUID taskId) {
        HouseholdTask task = taskRepository.findByIdForUpdate(taskId)
                .orElseThrow(() -> new TaskNotFoundException("Task not found."));
        UUID hid = task.getHousehold().getId();
        HouseholdMember myMember = memberRepository.findByHouseholdIdAndUserIdAndMembershipStatus(hid, userId, MembershipStatus.ACTIVE)
                .orElseThrow(() -> new ForbiddenException("NOT_HOUSEHOLD_MEMBER", "You do not have access to this task."));
        TaskAssignment active = assignmentRepository.findActiveByTaskIdWithUser(taskId).orElse(null);
        boolean isAssignee = active != null && active.getMembership().getUser().getId().equals(userId);
        if (!isAssignee && myMember.getRole() != HouseholdRole.ADMIN) {
            throw new ForbiddenException("FORBIDDEN", "Only the assigned member or admin can start this task.");
        }
        if (task.getStatus() != TaskStatus.PENDING) {
            return toResponse(task, active, userId, clock.instant());
        }
        task.setStatus(TaskStatus.IN_PROGRESS);
        task = taskRepository.saveAndFlush(task);
        activityService.record(hid, taskId, userId, TaskActivityType.TASK_STARTED, Map.of("title", task.getTitle()));
        realtimeService.publishTaskEventAfterCommit(activeMemberUserIds(hid), "TASK_UPDATED", hid, taskId);
        return toResponse(task, active, userId, clock.instant());
    }

    @Override
    @Transactional
    public TaskResponseDTO completeTask(UUID userId, UUID taskId, String completionNote) {
        HouseholdTask task = taskRepository.findByIdForUpdate(taskId)
                .orElseThrow(() -> new TaskNotFoundException("Task not found."));
        UUID hid = task.getHousehold().getId();
        HouseholdMember myMember = memberRepository.findByHouseholdIdAndUserIdAndMembershipStatus(hid, userId, MembershipStatus.ACTIVE)
                .orElseThrow(() -> new ForbiddenException("NOT_HOUSEHOLD_MEMBER", "You do not have access to this task."));
        TaskAssignment active = assignmentRepository.findActiveByTaskIdWithUser(taskId).orElse(null);
        boolean isAssignee = active != null && active.getMembership().getUser().getId().equals(userId);
        if (!isAssignee && myMember.getRole() != HouseholdRole.ADMIN) {
            throw new ForbiddenException("FORBIDDEN", "Only the assigned member or household admin can complete this task.");
        }
        if (task.getStatus() == TaskStatus.CANCELLED) {
            throw new BadRequestException("TASK_CANCELLED", "Cancelled tasks cannot be completed.");
        }
        // Idempotent: duplicate completion returns existing state without double-recording
        if (task.getStatus() == TaskStatus.COMPLETED) {
            return toResponse(task, active, userId, clock.instant());
        }

        Instant now = clock.instant();
        task.setStatus(TaskStatus.COMPLETED);
        task.setCompletedBy(myMember.getUser());
        task.setCompletedAt(now);
        task.setCompletionNote(validator.cleanOptional(completionNote, 500));
        task = taskRepository.saveAndFlush(task);

        rotationService.cancelRemindersForTask(taskId);
        swapRepository.findByHouseholdIdAndStatus(hid, TaskSwapStatus.PENDING).stream()
                .filter(sw -> sw.getOfferedTask().getId().equals(taskId) || sw.getRequestedTask().getId().equals(taskId))
                .forEach(sw -> {
                    sw.setStatus(TaskSwapStatus.CANCELLED);
                    sw.setRespondedAt(now);
                    swapRepository.save(sw);
                });

        activityService.record(hid, taskId, userId, TaskActivityType.TASK_COMPLETED,
                Map.of("title", task.getTitle(), "adminOverride", !isAssignee));

        List<UUID> members = activeMemberUserIds(hid);
        for (UUID uid : members) {
            if (!uid.equals(userId)) {
                eventPublisher.publishEvent(NotificationEvent.builder()
                        .recipientId(uid)
                        .actorId(userId)
                        .type(NotificationType.TASK_COMPLETED)
                        .category(NotificationCategory.TASKS)
                        .priority(NotificationPriority.LOW)
                        .title("Task completed")
                        .message(myMember.getUser().getFullName() + " completed " + task.getTitle() + ".")
                        .referenceType(TaskConstants.REF_TASK)
                        .referenceId(taskId)
                        .deduplicationKey("task_done:" + taskId + ":v" + task.getVersion() + ":" + uid)
                        .build());
            }
        }
        realtimeService.publishTaskEventAfterCommit(members, "TASK_COMPLETED", hid, taskId);
        return toResponse(task, active, userId, now);
    }

    @Override
    @Transactional
    public TaskResponseDTO reopenTask(UUID userId, UUID taskId) {
        HouseholdTask task = taskRepository.findByIdForUpdate(taskId)
                .orElseThrow(() -> new TaskNotFoundException("Task not found."));
        UUID hid = task.getHousehold().getId();
        HouseholdMember myMember = memberRepository.findByHouseholdIdAndUserIdAndMembershipStatus(hid, userId, MembershipStatus.ACTIVE)
                .orElseThrow(() -> new ForbiddenException("NOT_HOUSEHOLD_MEMBER", "You do not have access to this task."));
        TaskAssignment active = assignmentRepository.findActiveByTaskIdWithUser(taskId).orElse(null);
        boolean isAssignee = active != null && active.getMembership().getUser().getId().equals(userId);
        if (!isAssignee && myMember.getRole() != HouseholdRole.ADMIN) {
            throw new ForbiddenException("FORBIDDEN", "Only the assigned member or admin can reopen this task.");
        }
        if (task.getStatus() != TaskStatus.COMPLETED) {
            return toResponse(task, active, userId, clock.instant());
        }

        task.setStatus(TaskStatus.PENDING);
        task.setCompletedBy(null);
        task.setCompletedAt(null);
        task.setCompletionNote(null);
        task = taskRepository.saveAndFlush(task);

        if (active != null && active.getMembership().getMembershipStatus() == MembershipStatus.ACTIVE) {
            rotationService.scheduleRemindersForAssignment(task, active.getMembership().getId());
        }
        activityService.record(hid, taskId, userId, TaskActivityType.TASK_REOPENED, Map.of("title", task.getTitle()));
        if (active != null && !active.getMembership().getUser().getId().equals(userId)) {
            eventPublisher.publishEvent(NotificationEvent.builder()
                    .recipientId(active.getMembership().getUser().getId())
                    .actorId(userId)
                    .type(NotificationType.TASK_REOPENED)
                    .category(NotificationCategory.TASKS)
                    .priority(NotificationPriority.NORMAL)
                    .title("Task reopened")
                    .message(task.getTitle() + " was reopened.")
                    .referenceType(TaskConstants.REF_TASK)
                    .referenceId(taskId)
                    .deduplicationKey("task_reopen:" + taskId + ":v" + task.getVersion())
                    .build());
        }
        realtimeService.publishTaskEventAfterCommit(activeMemberUserIds(hid), "TASK_REOPENED", hid, taskId);
        return toResponse(task, active, userId, clock.instant());
    }

    @Override
    @Transactional(readOnly = true)
    public TaskSummaryResponseDTO getSummary(UUID userId) {
        HouseholdMember myMember = memberRepository.findActiveByUserId(userId).orElse(null);
        if (myMember == null) return TaskSummaryResponseDTO.builder().build();
        UUID hid = myMember.getHousehold().getId();
        List<HouseholdTask> all = taskRepository.findAllByHouseholdId(hid);
        Map<UUID, TaskAssignment> assignMap = loadAssignmentsMap(all);
        return computeSummary(all, assignMap, userId, hid, clock.instant());
    }

    @Override
    @Transactional(readOnly = true)
    public List<TaskResponseDTO> getCalendarTasks(
            UUID userId,
            Instant from,
            Instant to,
            UUID assigneeUserId,
            String category,
            boolean mineOnly
    ) {
        HouseholdMember myMember = memberRepository.findActiveByUserId(userId).orElse(null);
        if (myMember == null) return List.of();
        UUID hid = myMember.getHousehold().getId();
        Instant now = clock.instant();

        List<HouseholdTask> materialized = taskRepository.findByHouseholdIdAndDueBetween(hid, from, to);
        Map<UUID, TaskAssignment> assignMap = loadAssignmentsMap(materialized);
        Map<UUID, String> avatars = loadAvatarsForHousehold(hid);
        Set<UUID> pendingSwaps = loadPendingSwapTaskIds(hid);

        Set<String> existingKeys = new HashSet<>();
        List<TaskResponseDTO> results = new ArrayList<>();
        for (HouseholdTask t : materialized) {
            if (t.getSchedule() != null && t.getScheduledOccurrenceAt() != null) {
                existingKeys.add(t.getSchedule().getId() + ":" + t.getScheduledOccurrenceAt().getEpochSecond());
            }
            TaskResponseDTO dto = mapper.toDTO(t, assignMap.get(t.getId()), userId, avatars, pendingSwaps.contains(t.getId()), now);
            if (matchesCalendarFilters(dto, assigneeUserId, category, mineOnly)) {
                results.add(dto);
            }
        }

        // Project unmaterialized future recurring occurrences cleanly as scheduled previews
        List<TaskSchedule> activeSchedules = scheduleRepository.findByHouseholdIdAndStatus(hid, ScheduleStatus.ACTIVE);
        if (!activeSchedules.isEmpty()) {
            Map<UUID, List<TaskRotationMember>> partsMap = new HashMap<>();
            rotationMemberRepository.findByScheduleIdInOrdered(activeSchedules.stream().map(TaskSchedule::getId).toList())
                    .forEach(r -> partsMap.computeIfAbsent(r.getSchedule().getId(), k -> new ArrayList<>()).add(r));

            for (TaskSchedule s : activeSchedules) {
                if (s.getNextOccurrenceAt() == null || !s.getNextOccurrenceAt().isBefore(to)) continue;
                List<TaskRotationMember> eligible = partsMap.getOrDefault(s.getId(), List.of()).stream()
                        .filter(TaskRotationMember::isActive)
                        .filter(r -> r.getMembership().getMembershipStatus() == MembershipStatus.ACTIVE)
                        .toList();
                int cursor = s.getRotationCursor();
                Instant occ = s.getNextOccurrenceAt();
                int guard = 0;
                ZoneId zone = calculator.resolveZone(s.getTimezone());
                while (occ.isBefore(to) && guard < 45) {
                    guard++;
                    if (s.getEndDate() != null && occ.atZone(zone).toLocalDate().isAfter(s.getEndDate())) break;
                    String k = s.getId() + ":" + occ.getEpochSecond();
                    UUID uid = null;
                    String name = null;
                    String avatar = null;
                    if (s.getAssignmentMode() == AssignmentMode.FIXED_MEMBER && s.getFixedMember() != null
                            && s.getFixedMember().getMembershipStatus() == MembershipStatus.ACTIVE) {
                        uid = s.getFixedMember().getUser().getId();
                        name = s.getFixedMember().getUser().getFullName();
                        avatar = avatars.get(uid);
                    } else if (s.getAssignmentMode() == AssignmentMode.ROUND_ROBIN && !eligible.isEmpty()) {
                        TaskRotationMember pick = calculator.pickMemberAtCursor(eligible, cursor).orElse(null);
                        if (pick != null) {
                            uid = pick.getMembership().getUser().getId();
                            name = pick.getMembership().getUser().getFullName();
                            avatar = avatars.get(uid);
                        }
                        cursor = calculator.nextCursor(cursor, eligible.size());
                    }
                    if (!occ.isBefore(from) && !existingKeys.contains(k)) {
                        TaskResponseDTO proj = TaskResponseDTO.builder()
                                .id(null)
                                .householdId(hid)
                                .title(s.getTitle())
                                .description(s.getDescription())
                                .category(s.getCategory())
                                .categoryLabel(s.getCategory().getLabel())
                                .categoryIcon(s.getCategory().getIcon())
                                .priority(s.getPriority())
                                .status(TaskStatus.PENDING)
                                .dueAt(occ)
                                .assigneeUserId(uid)
                                .assigneeName(name)
                                .assigneeAvatarUrl(avatar)
                                .assignedToMe(uid != null && uid.equals(userId))
                                .scheduleId(s.getId())
                                .scheduledOccurrenceAt(occ)
                                .recurrenceType(s.getRecurrenceType())
                                .recurring(true)
                                .projected(true)
                                .build();
                        if (matchesCalendarFilters(proj, assigneeUserId, category, mineOnly)) {
                            results.add(proj);
                        }
                    }
                    occ = calculator.computeNextOccurrence(
                            occ, s.getRecurrenceType(), s.getRecurrenceInterval(), s.getRecurrenceUnit(),
                            calculator.parseDays(s.getRecurrenceDays()), s.getTargetDayOfMonth(),
                            s.getLocalDueTime(), s.getTimezone());
                }
            }
        }
        results.sort(Comparator.comparing(TaskResponseDTO::getDueAt, Comparator.nullsLast(Comparator.naturalOrder())));
        return results;
    }

    private boolean matchesCalendarFilters(TaskResponseDTO dto, UUID assigneeUserId, String category, boolean mineOnly) {
        if (dto.getStatus() == TaskStatus.CANCELLED) return false;
        if (mineOnly && !dto.isAssignedToMe()) return false;
        if (assigneeUserId != null && !assigneeUserId.equals(dto.getAssigneeUserId())) return false;
        if (category != null && !category.isBlank() && !dto.getCategory().name().equalsIgnoreCase(category.trim())) return false;
        return true;
    }

    private TaskSummaryResponseDTO computeSummary(
            List<HouseholdTask> all,
            Map<UUID, TaskAssignment> assignMap,
            UUID userId,
            UUID householdId,
            Instant now
    ) {
        ZoneId zone = ZoneId.of(TaskConstants.DEFAULT_TIMEZONE);
        LocalDate today = now.atZone(zone).toLocalDate();
        long todayPending = 0, todayCompleted = 0, overdue = 0, myPending = 0, unassigned = 0;

        for (HouseholdTask t : all) {
            if (t.getStatus() == TaskStatus.CANCELLED) continue;
            TaskAssignment a = assignMap.get(t.getId());
            boolean isOpen = t.getStatus() == TaskStatus.PENDING || t.getStatus() == TaskStatus.IN_PROGRESS;
            if (isOpen && a == null) unassigned++;
            if (isOpen && a != null && a.getMembership().getUser().getId().equals(userId)) myPending++;
            if (isOpen && t.getDueAt() != null && t.getDueAt().isBefore(now)) overdue++;

            if (t.getDueAt() != null && t.getDueAt().atZone(zone).toLocalDate().equals(today)) {
                if (t.getStatus() == TaskStatus.COMPLETED) todayCompleted++;
                else if (isOpen) todayPending++;
            }
        }
        long todayTotal = todayPending + todayCompleted;
        int pct = todayTotal > 0 ? (int) Math.round((todayCompleted * 100.0) / todayTotal) : 0;
        long pendingSwaps = swapRepository.findForUserInHousehold(householdId, userId).stream()
                .filter(s -> s.getStatus() == TaskSwapStatus.PENDING && s.getRecipient().getId().equals(userId))
                .count();

        return TaskSummaryResponseDTO.builder()
                .todayPending(todayPending)
                .todayCompleted(todayCompleted)
                .overdueCount(overdue)
                .myPending(myPending)
                .unassignedCount(unassigned)
                .pendingSwapsForMe(pendingSwaps)
                .todayCompletionPct(pct)
                .build();
    }

    private Comparator<TaskResponseDTO> buildComparator(String sort) {
        if ("DUE_DESC".equalsIgnoreCase(sort)) {
            return Comparator.comparing(TaskResponseDTO::getDueAt, Comparator.nullsLast(Comparator.reverseOrder()));
        }
        if ("PRIORITY_DESC".equalsIgnoreCase(sort)) {
            return Comparator.comparingInt((TaskResponseDTO d) -> d.getPriority() == TaskPriority.HIGH ? 0 : d.getPriority() == TaskPriority.MEDIUM ? 1 : 2)
                    .thenComparing(TaskResponseDTO::getDueAt, Comparator.nullsLast(Comparator.naturalOrder()));
        }
        if ("CREATED_DESC".equalsIgnoreCase(sort)) {
            return Comparator.comparing(TaskResponseDTO::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder()));
        }
        return Comparator.comparing(TaskResponseDTO::getDueAt, Comparator.nullsLast(Comparator.naturalOrder()));
    }

    private Map<UUID, TaskAssignment> loadAssignmentsMap(List<HouseholdTask> tasks) {
        Map<UUID, TaskAssignment> map = new HashMap<>();
        if (tasks.isEmpty()) return map;
        List<UUID> ids = tasks.stream().map(HouseholdTask::getId).toList();
        assignmentRepository.findActiveByTaskIdInWithUser(ids).forEach(a -> map.put(a.getTask().getId(), a));
        return map;
    }

    private Map<UUID, String> loadAvatarsForHousehold(UUID householdId) {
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

    private Set<UUID> loadPendingSwapTaskIds(UUID householdId) {
        Set<UUID> ids = new HashSet<>();
        swapRepository.findByHouseholdIdAndStatus(householdId, TaskSwapStatus.PENDING).forEach(s -> {
            ids.add(s.getOfferedTask().getId());
            ids.add(s.getRequestedTask().getId());
        });
        return ids;
    }

    private List<UUID> activeMemberUserIds(UUID householdId) {
        return memberRepository.findActiveByHouseholdIdWithUser(householdId).stream()
                .map(m -> m.getUser().getId()).toList();
    }

    private TaskResponseDTO toResponse(HouseholdTask t, TaskAssignment active, UUID viewerId, Instant now) {
        Map<UUID, String> avatars = new HashMap<>();
        if (active != null) {
            UUID uid = active.getMembership().getUser().getId();
            userProfileRepository.findAllByUserIdInWithUser(List.of(uid)).stream()
                    .filter(p -> p.getProfileImageKey() != null && !p.getProfileImageKey().isBlank())
                    .findFirst()
                    .ifPresent(p -> avatars.put(uid, "/api/v1/files/avatars/" + p.getProfileImageKey()));
        }
        return mapper.toDTO(t, active, viewerId, avatars, swapRepository.existsPendingForTask(t.getId()), now);
    }
}
