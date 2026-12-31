package com.flatsync.taskrotation.serviceimpl;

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
import com.flatsync.task.enums.TaskCategory;
import com.flatsync.task.enums.TaskPriority;
import com.flatsync.task.service.TaskRealtimeService;
import com.flatsync.task.validator.TaskValidator;
import com.flatsync.taskrotation.calculator.RoundRobinRotationCalculator;
import com.flatsync.taskrotation.constants.TaskRotationConstants;
import com.flatsync.taskrotation.entity.TaskRotationMember;
import com.flatsync.taskrotation.entity.TaskSchedule;
import com.flatsync.taskrotation.enums.AssignmentMode;
import com.flatsync.taskrotation.enums.ScheduleStatus;
import com.flatsync.taskrotation.exception.TaskScheduleNotFoundException;
import com.flatsync.taskrotation.repository.TaskRotationMemberRepository;
import com.flatsync.taskrotation.repository.TaskScheduleRepository;
import com.flatsync.taskrotation.requestdtos.CreateTaskScheduleRequestDTO;
import com.flatsync.taskrotation.requestdtos.UpdateTaskScheduleRequestDTO;
import com.flatsync.taskrotation.responsedtos.RotationPreviewResponseDTO;
import com.flatsync.taskrotation.responsedtos.TaskScheduleResponseDTO;
import com.flatsync.taskrotation.service.TaskRotationService;
import com.flatsync.taskrotation.service.TaskScheduleService;
import com.flatsync.taskrotation.validator.TaskScheduleValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TaskScheduleServiceImpl implements TaskScheduleService {

    private final TaskScheduleRepository scheduleRepository;
    private final TaskRotationMemberRepository rotationMemberRepository;
    private final HouseholdMemberRepository memberRepository;
    private final UserProfileRepository userProfileRepository;
    private final RoundRobinRotationCalculator calculator;
    private final TaskScheduleValidator scheduleValidator;
    private final TaskValidator taskValidator;
    private final TaskRotationService rotationService;
    private final TaskRealtimeService realtimeService;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    @Override
    @Transactional
    public TaskScheduleResponseDTO createSchedule(UUID userId, CreateTaskScheduleRequestDTO request) {
        HouseholdMember myMember = memberRepository.findActiveByUserId(userId)
                .orElseThrow(() -> new BadRequestException("NO_ACTIVE_HOUSEHOLD", "Join or create a household first."));
        Household household = myMember.getHousehold();
        boolean isAdmin = myMember.getRole() == HouseholdRole.ADMIN;

        if (!isAdmin && request.getAssignmentMode() == AssignmentMode.ROUND_ROBIN) {
            throw new ForbiddenException("ADMIN_REQUIRED", "Only the household admin can configure automatic rotation schedules.");
        }
        if (!isAdmin && request.getAssignmentMode() == AssignmentMode.FIXED_MEMBER
                && request.getFixedMemberUserId() != null && !request.getFixedMemberUserId().equals(userId)) {
            throw new ForbiddenException("ADMIN_REQUIRED", "Only the household admin can assign recurring tasks to other members.");
        }

        int interval = request.getRecurrenceInterval() != null ? request.getRecurrenceInterval() : 1;
        scheduleValidator.validateScheduleConfig(
                request.getRecurrenceType(), interval, request.getStartDate(), request.getEndDate(),
                request.getAssignmentMode(), request.getRotationMemberUserIds()
        );

        String tz = (request.getTimezone() != null && !request.getTimezone().isBlank())
                ? request.getTimezone().trim() : TaskConstants.DEFAULT_TIMEZONE;
        LocalTime dueTime = request.getLocalDueTime() != null ? request.getLocalDueTime() : LocalTime.of(20, 0);
        Instant firstOcc = calculator.computeFirstOccurrence(
                request.getRecurrenceType(), interval, request.getRecurrenceUnit(),
                request.getRecurrenceDays(), request.getTargetDayOfMonth(),
                request.getStartDate(), dueTime, tz
        );

        HouseholdMember fixedMember = null;
        if (request.getAssignmentMode() == AssignmentMode.FIXED_MEMBER && request.getFixedMemberUserId() != null) {
            fixedMember = memberRepository.findByHouseholdIdAndUserIdAndMembershipStatus(
                    household.getId(), request.getFixedMemberUserId(), MembershipStatus.ACTIVE)
                    .orElseThrow(() -> new ResourceNotFoundException("MEMBER_NOT_FOUND", "Assigned member is not active in this household."));
        }

        TaskSchedule schedule = scheduleRepository.saveAndFlush(TaskSchedule.builder()
                .household(household)
                .createdBy(myMember.getUser())
                .title(taskValidator.requireClean(request.getTitle(), "Task title", 160))
                .description(taskValidator.cleanOptional(request.getDescription(), 1000))
                .category(request.getCategory() != null ? request.getCategory() : TaskCategory.OTHER)
                .priority(request.getPriority() != null ? request.getPriority() : TaskPriority.MEDIUM)
                .recurrenceType(request.getRecurrenceType())
                .recurrenceInterval(interval)
                .recurrenceUnit(request.getRecurrenceUnit())
                .recurrenceDays(calculator.serializeDays(request.getRecurrenceDays()))
                .targetDayOfMonth(request.getTargetDayOfMonth())
                .localDueTime(dueTime)
                .timezone(tz)
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .assignmentMode(request.getAssignmentMode())
                .fixedMember(fixedMember)
                .nextOccurrenceAt(firstOcc)
                .rotationCursor(0)
                .skipUnavailable(Boolean.TRUE.equals(request.getSkipUnavailable()))
                .status(ScheduleStatus.ACTIVE)
                .build());

        if (request.getAssignmentMode() == AssignmentMode.ROUND_ROBIN) {
            int startCursor = saveRotationMembers(schedule, household.getId(),
                    request.getRotationMemberUserIds(), request.getStartingMemberUserId());
            schedule.setRotationCursor(startCursor);
            scheduleRepository.saveAndFlush(schedule);
        }

        // Materialize occurrences inside the rolling 7-day window immediately
        Instant windowEnd = clock.instant().plus(Duration.ofDays(TaskRotationConstants.ROLLING_WINDOW_DAYS));
        rotationService.generateForSchedule(schedule.getId(), windowEnd);

        // Reload fresh state after generation
        schedule = scheduleRepository.findByIdWithDetails(schedule.getId()).orElse(schedule);
        notifyScheduleUpdated(household.getId(), userId, schedule, "New recurring schedule added: " + schedule.getTitle());
        return toDTO(schedule, loadParticipantsMap(List.of(schedule.getId())), loadAvatarsForHousehold(household.getId()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<TaskScheduleResponseDTO> listSchedules(UUID userId) {
        HouseholdMember myMember = memberRepository.findActiveByUserId(userId).orElse(null);
        if (myMember == null) return List.of();
        UUID hid = myMember.getHousehold().getId();
        List<TaskSchedule> list = scheduleRepository.findAllByHouseholdId(hid);
        if (list.isEmpty()) return List.of();
        Map<UUID, List<TaskRotationMember>> partsMap = loadParticipantsMap(list.stream().map(TaskSchedule::getId).toList());
        Map<UUID, String> avatars = loadAvatarsForHousehold(hid);
        return list.stream().map(s -> toDTO(s, partsMap, avatars)).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public TaskScheduleResponseDTO getSchedule(UUID userId, UUID scheduleId) {
        TaskSchedule s = requireMemberAccess(userId, scheduleId);
        return toDTO(s, loadParticipantsMap(List.of(s.getId())), loadAvatarsForHousehold(s.getHousehold().getId()));
    }

    @Override
    @Transactional
    public TaskScheduleResponseDTO updateSchedule(UUID userId, UUID scheduleId, UpdateTaskScheduleRequestDTO request) {
        TaskSchedule s = requireAdminAccess(userId, scheduleId);
        if (request.getTitle() != null) s.setTitle(taskValidator.requireClean(request.getTitle(), "Task title", 160));
        if (request.getDescription() != null) s.setDescription(taskValidator.cleanOptional(request.getDescription(), 1000));
        if (request.getCategory() != null) s.setCategory(request.getCategory());
        if (request.getPriority() != null) s.setPriority(request.getPriority());
        if (request.getRecurrenceType() != null) s.setRecurrenceType(request.getRecurrenceType());
        if (request.getRecurrenceInterval() != null) s.setRecurrenceInterval(Math.max(1, request.getRecurrenceInterval()));
        if (request.getRecurrenceUnit() != null) s.setRecurrenceUnit(request.getRecurrenceUnit());
        if (request.getRecurrenceDays() != null) s.setRecurrenceDays(calculator.serializeDays(request.getRecurrenceDays()));
        if (request.getTargetDayOfMonth() != null) s.setTargetDayOfMonth(request.getTargetDayOfMonth());
        if (request.getLocalDueTime() != null) s.setLocalDueTime(request.getLocalDueTime());
        if (request.getTimezone() != null && !request.getTimezone().isBlank()) s.setTimezone(request.getTimezone().trim());
        if (request.getEndDate() != null) s.setEndDate(request.getEndDate());
        if (request.getSkipUnavailable() != null) s.setSkipUnavailable(request.getSkipUnavailable());
        if (request.getAssignmentMode() != null) s.setAssignmentMode(request.getAssignmentMode());

        if (s.getAssignmentMode() == AssignmentMode.FIXED_MEMBER && request.getFixedMemberUserId() != null) {
            HouseholdMember fm = memberRepository.findByHouseholdIdAndUserIdAndMembershipStatus(
                    s.getHousehold().getId(), request.getFixedMemberUserId(), MembershipStatus.ACTIVE)
                    .orElseThrow(() -> new ResourceNotFoundException("MEMBER_NOT_FOUND", "Fixed member is not active."));
            s.setFixedMember(fm);
        } else if (s.getAssignmentMode() == AssignmentMode.ROUND_ROBIN && request.getRotationMemberUserIds() != null) {
            int newCursor = saveRotationMembers(s, s.getHousehold().getId(),
                    request.getRotationMemberUserIds(), request.getStartingMemberUserId());
            s.setRotationCursor(newCursor);
        }

        s = scheduleRepository.saveAndFlush(s);
        notifyScheduleUpdated(s.getHousehold().getId(), userId, s, "Rotation updated for " + s.getTitle());
        return toDTO(s, loadParticipantsMap(List.of(s.getId())), loadAvatarsForHousehold(s.getHousehold().getId()));
    }

    @Override
    @Transactional
    public TaskScheduleResponseDTO pauseSchedule(UUID userId, UUID scheduleId) {
        TaskSchedule s = requireAdminAccess(userId, scheduleId);
        if (s.getStatus() == ScheduleStatus.ENDED) {
            throw new BadRequestException("SCHEDULE_ENDED", "Ended schedules cannot be paused.");
        }
        s.setStatus(ScheduleStatus.PAUSED);
        s = scheduleRepository.saveAndFlush(s);
        notifyScheduleUpdated(s.getHousehold().getId(), userId, s, s.getTitle() + " rotation was paused.");
        return toDTO(s, loadParticipantsMap(List.of(s.getId())), loadAvatarsForHousehold(s.getHousehold().getId()));
    }

    @Override
    @Transactional
    public TaskScheduleResponseDTO resumeSchedule(UUID userId, UUID scheduleId) {
        TaskSchedule s = requireAdminAccess(userId, scheduleId);
        if (s.getStatus() == ScheduleStatus.ENDED) {
            throw new BadRequestException("SCHEDULE_ENDED", "Ended schedules cannot be resumed.");
        }
        s.setStatus(ScheduleStatus.ACTIVE);
        if (s.getNextOccurrenceAt() == null || s.getNextOccurrenceAt().isBefore(clock.instant())) {
            s.setNextOccurrenceAt(calculator.computeFirstOccurrence(
                    s.getRecurrenceType(), s.getRecurrenceInterval(), s.getRecurrenceUnit(),
                    calculator.parseDays(s.getRecurrenceDays()), s.getTargetDayOfMonth(),
                    clock.instant().atZone(calculator.resolveZone(s.getTimezone())).toLocalDate(),
                    s.getLocalDueTime(), s.getTimezone()
            ));
        }
        s = scheduleRepository.saveAndFlush(s);
        Instant windowEnd = clock.instant().plus(Duration.ofDays(TaskRotationConstants.ROLLING_WINDOW_DAYS));
        rotationService.generateForSchedule(s.getId(), windowEnd);
        s = scheduleRepository.findByIdWithDetails(s.getId()).orElse(s);
        notifyScheduleUpdated(s.getHousehold().getId(), userId, s, s.getTitle() + " rotation was resumed.");
        return toDTO(s, loadParticipantsMap(List.of(s.getId())), loadAvatarsForHousehold(s.getHousehold().getId()));
    }

    @Override
    @Transactional
    public TaskScheduleResponseDTO endSchedule(UUID userId, UUID scheduleId) {
        TaskSchedule s = requireAdminAccess(userId, scheduleId);
        s.setStatus(ScheduleStatus.ENDED);
        s.setNextOccurrenceAt(null);
        s = scheduleRepository.saveAndFlush(s);
        notifyScheduleUpdated(s.getHousehold().getId(), userId, s, s.getTitle() + " rotation has ended.");
        return toDTO(s, loadParticipantsMap(List.of(s.getId())), loadAvatarsForHousehold(s.getHousehold().getId()));
    }

    @Override
    @Transactional(readOnly = true)
    public RotationPreviewResponseDTO previewSchedule(UUID userId, UUID scheduleId, int count) {
        TaskSchedule s = requireMemberAccess(userId, scheduleId);
        List<TaskRotationMember> parts = rotationMemberRepository.findByScheduleIdOrdered(scheduleId);
        Map<UUID, String> avatars = loadAvatarsForHousehold(s.getHousehold().getId());
        int safeCount = Math.min(Math.max(count, 1), 12);
        return RotationPreviewResponseDTO.builder()
                .scheduleId(s.getId())
                .frequencyLabel(calculator.formatFrequencyLabel(
                        s.getRecurrenceType(), s.getRecurrenceInterval(), s.getRecurrenceUnit(),
                        calculator.parseDays(s.getRecurrenceDays()), s.getTargetDayOfMonth(), s.getLocalDueTime()))
                .occurrences(buildPreview(s, parts, avatars, safeCount))
                .build();
    }

    private int saveRotationMembers(TaskSchedule schedule, UUID householdId, List<UUID> memberUserIds, UUID startingUserId) {
        rotationMemberRepository.deleteByScheduleId(schedule.getId());
        rotationMemberRepository.flush();
        if (memberUserIds == null || memberUserIds.isEmpty()) {
            return 0;
        }
        List<UUID> distinct = memberUserIds.stream().distinct().toList();
        int order = 0;
        int startCursor = 0;
        for (UUID uid : distinct) {
            HouseholdMember m = memberRepository.findByHouseholdIdAndUserIdAndMembershipStatus(
                    householdId, uid, MembershipStatus.ACTIVE)
                    .orElseThrow(() -> new ResourceNotFoundException("MEMBER_NOT_FOUND", "Selected rotation member is not active."));
            if (startingUserId != null && startingUserId.equals(uid)) {
                startCursor = order;
            }
            rotationMemberRepository.save(TaskRotationMember.builder()
                    .schedule(schedule)
                    .membership(m)
                    .rotationOrder(order++)
                    .active(true)
                    .build());
        }
        rotationMemberRepository.flush();
        return startCursor;
    }

    private TaskSchedule requireMemberAccess(UUID userId, UUID scheduleId) {
        TaskSchedule s = scheduleRepository.findByIdWithDetails(scheduleId)
                .orElseThrow(() -> new TaskScheduleNotFoundException("Task schedule not found."));
        memberRepository.findByHouseholdIdAndUserIdAndMembershipStatus(
                s.getHousehold().getId(), userId, MembershipStatus.ACTIVE)
                .orElseThrow(() -> new ForbiddenException("NOT_HOUSEHOLD_MEMBER", "You do not have access to this schedule."));
        return s;
    }

    private TaskSchedule requireAdminAccess(UUID userId, UUID scheduleId) {
        TaskSchedule s = scheduleRepository.findByIdWithDetails(scheduleId)
                .orElseThrow(() -> new TaskScheduleNotFoundException("Task schedule not found."));
        memberRepository.findByHouseholdIdAndUserIdAndMembershipStatus(
                s.getHousehold().getId(), userId, MembershipStatus.ACTIVE)
                .filter(m -> m.getRole() == HouseholdRole.ADMIN)
                .orElseThrow(() -> new ForbiddenException("ADMIN_REQUIRED", "Only the household admin can manage rotation schedules."));
        return s;
    }

    private void notifyScheduleUpdated(UUID householdId, UUID actorId, TaskSchedule s, String message) {
        List<HouseholdMember> active = memberRepository.findActiveByHouseholdIdWithUser(householdId);
        List<UUID> recipientIds = active.stream().map(m -> m.getUser().getId()).toList();
        for (UUID uid : recipientIds) {
            if (!uid.equals(actorId)) {
                eventPublisher.publishEvent(NotificationEvent.builder()
                        .recipientId(uid)
                        .actorId(actorId)
                        .type(NotificationType.TASK_ROTATION_UPDATED)
                        .category(NotificationCategory.TASKS)
                        .priority(NotificationPriority.LOW)
                        .title("Task rotation updated")
                        .message(message)
                        .referenceType(TaskConstants.REF_TASK_SCHEDULE)
                        .referenceId(s.getId())
                        .deduplicationKey("task_sched:" + s.getId() + ":v" + s.getVersion() + ":" + uid)
                        .build());
            }
        }
        realtimeService.publishTaskEventAfterCommit(recipientIds, "SCHEDULE_UPDATED", householdId, null);
    }

    private Map<UUID, List<TaskRotationMember>> loadParticipantsMap(List<UUID> scheduleIds) {
        Map<UUID, List<TaskRotationMember>> map = new HashMap<>();
        if (scheduleIds.isEmpty()) return map;
        rotationMemberRepository.findByScheduleIdInOrdered(scheduleIds)
                .forEach(r -> map.computeIfAbsent(r.getSchedule().getId(), k -> new ArrayList<>()).add(r));
        return map;
    }

    private Map<UUID, String> loadAvatarsForHousehold(UUID householdId) {
        List<UUID> uids = memberRepository.findActiveByHouseholdIdWithUser(householdId).stream()
                .map(m -> m.getUser().getId()).toList();
        Map<UUID, String> avatars = new HashMap<>();
        if (!uids.isEmpty()) {
            for (UserProfile p : userProfileRepository.findAllByUserIdInWithUser(uids)) {
                if (p.getProfileImageKey() != null && !p.getProfileImageKey().isBlank()) {
                    avatars.put(p.getUser().getId(), "/api/v1/files/avatars/" + p.getProfileImageKey());
                }
            }
        }
        return avatars;
    }

    private List<RotationPreviewResponseDTO.OccurrencePreview> buildPreview(
            TaskSchedule s,
            List<TaskRotationMember> parts,
            Map<UUID, String> avatars,
            int count
    ) {
        List<Instant> dates = calculator.projectOccurrences(
                s.getNextOccurrenceAt(), s.getEndDate(),
                s.getRecurrenceType(), s.getRecurrenceInterval(), s.getRecurrenceUnit(),
                calculator.parseDays(s.getRecurrenceDays()), s.getTargetDayOfMonth(),
                s.getLocalDueTime(), s.getTimezone(), count
        );
        List<TaskRotationMember> eligible = parts.stream()
                .filter(TaskRotationMember::isActive)
                .filter(r -> r.getMembership().getMembershipStatus() == MembershipStatus.ACTIVE)
                .toList();
        List<RotationPreviewResponseDTO.OccurrencePreview> out = new ArrayList<>();
        int cursor = s.getRotationCursor();
        for (int i = 0; i < dates.size(); i++) {
            UUID uid = null;
            String name = "Unassigned";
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
            out.add(RotationPreviewResponseDTO.OccurrencePreview.builder()
                    .sequenceIndex(i)
                    .occurrenceAt(dates.get(i))
                    .assigneeUserId(uid)
                    .assigneeName(name)
                    .assigneeAvatarUrl(avatar)
                    .build());
        }
        return out;
    }

    private TaskScheduleResponseDTO toDTO(
            TaskSchedule s,
            Map<UUID, List<TaskRotationMember>> partsMap,
            Map<UUID, String> avatars
    ) {
        List<TaskRotationMember> parts = partsMap.getOrDefault(s.getId(), List.of());
        List<RotationPreviewResponseDTO.OccurrencePreview> preview = buildPreview(s, parts, avatars, TaskRotationConstants.DEFAULT_PREVIEW_COUNT);
        String curName = preview.isEmpty() ? null : preview.get(0).getAssigneeName();
        String curAv = preview.isEmpty() ? null : preview.get(0).getAssigneeAvatarUrl();
        String nextName = preview.size() > 1 ? preview.get(1).getAssigneeName() : curName;
        String nextAv = preview.size() > 1 ? preview.get(1).getAssigneeAvatarUrl() : curAv;

        return TaskScheduleResponseDTO.builder()
                .id(s.getId())
                .householdId(s.getHousehold().getId())
                .title(s.getTitle())
                .description(s.getDescription())
                .category(s.getCategory())
                .categoryLabel(s.getCategory().getLabel())
                .categoryIcon(s.getCategory().getIcon())
                .priority(s.getPriority())
                .recurrenceType(s.getRecurrenceType())
                .recurrenceInterval(s.getRecurrenceInterval())
                .recurrenceUnit(s.getRecurrenceUnit())
                .recurrenceDays(calculator.parseDays(s.getRecurrenceDays()))
                .targetDayOfMonth(s.getTargetDayOfMonth())
                .localDueTime(s.getLocalDueTime())
                .timezone(s.getTimezone())
                .startDate(s.getStartDate())
                .endDate(s.getEndDate())
                .frequencyLabel(calculator.formatFrequencyLabel(
                        s.getRecurrenceType(), s.getRecurrenceInterval(), s.getRecurrenceUnit(),
                        calculator.parseDays(s.getRecurrenceDays()), s.getTargetDayOfMonth(), s.getLocalDueTime()))
                .assignmentMode(s.getAssignmentMode())
                .rotationCursor(s.getRotationCursor())
                .skipUnavailable(s.isSkipUnavailable())
                .status(s.getStatus())
                .nextOccurrenceAt(s.getNextOccurrenceAt())
                .lastGeneratedAt(s.getLastGeneratedAt())
                .participants(parts.stream().map(r -> TaskScheduleResponseDTO.RotationParticipantDTO.builder()
                        .membershipId(r.getMembership().getId())
                        .userId(r.getMembership().getUser().getId())
                        .displayName(r.getMembership().getUser().getFullName())
                        .avatarUrl(avatars.get(r.getMembership().getUser().getId()))
                        .rotationOrder(r.getRotationOrder())
                        .active(r.isActive() && r.getMembership().getMembershipStatus() == MembershipStatus.ACTIVE)
                        .build()).toList())
                .currentAssigneeName(curName)
                .currentAssigneeAvatarUrl(curAv)
                .nextAssigneeName(nextName)
                .nextAssigneeAvatarUrl(nextAv)
                .upcomingPreview(preview)
                .createdAt(s.getCreatedAt())
                .updatedAt(s.getUpdatedAt())
                .build();
    }
}
