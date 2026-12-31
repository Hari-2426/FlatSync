package com.flatsync.task.serviceimpl;

import com.flatsync.authentication.exception.ConflictException;
import com.flatsync.exception.BadRequestException;
import com.flatsync.exception.ForbiddenException;
import com.flatsync.exception.ResourceNotFoundException;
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
import com.flatsync.task.enums.TaskStatus;
import com.flatsync.task.exception.TaskNotFoundException;
import com.flatsync.task.mapper.TaskMapper;
import com.flatsync.task.repository.HouseholdTaskRepository;
import com.flatsync.task.repository.TaskAssignmentRepository;
import com.flatsync.task.responsedtos.TaskResponseDTO;
import com.flatsync.task.service.TaskActivityService;
import com.flatsync.task.service.TaskAssignmentService;
import com.flatsync.task.service.TaskRealtimeService;
import com.flatsync.taskrotation.service.TaskRotationService;
import com.flatsync.taskswap.repository.TaskSwapRequestRepository;
import com.flatsync.user.entity.User;
import com.flatsync.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TaskAssignmentServiceImpl implements TaskAssignmentService {

    private final HouseholdTaskRepository taskRepository;
    private final TaskAssignmentRepository assignmentRepository;
    private final HouseholdMemberRepository memberRepository;
    private final TaskSwapRequestRepository swapRepository;
    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;
    private final TaskActivityService activityService;
    private final TaskRotationService rotationService;
    private final TaskRealtimeService realtimeService;
    private final TaskMapper taskMapper;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    @Override
    @Transactional
    public TaskResponseDTO claimTask(UUID userId, UUID taskId) {
        HouseholdTask task = taskRepository.findByIdForUpdate(taskId)
                .orElseThrow(() -> new TaskNotFoundException("Task not found."));
        UUID householdId = task.getHousehold().getId();
        HouseholdMember member = memberRepository
                .findByHouseholdIdAndUserIdAndMembershipStatus(householdId, userId, MembershipStatus.ACTIVE)
                .orElseThrow(() -> new ForbiddenException("NOT_HOUSEHOLD_MEMBER", "You do not have access to this task."));

        if (task.getStatus() == TaskStatus.COMPLETED || task.getStatus() == TaskStatus.CANCELLED) {
            throw new BadRequestException("TASK_CLOSED", "Closed tasks cannot be claimed.");
        }
        if (assignmentRepository.findActiveByTaskIdWithUser(taskId).isPresent()) {
            throw new ConflictException("TASK_ALREADY_CLAIMED", "This task has already been claimed by another member.");
        }

        Instant now = clock.instant();
        User user = member.getUser();
        TaskAssignment assignment = assignmentRepository.saveAndFlush(TaskAssignment.builder()
                .task(task)
                .membership(member)
                .assignedBy(user)
                .assignmentType(AssignmentType.SELF_ASSIGNED)
                .assignedAt(now)
                .status(AssignmentStatus.ACTIVE)
                .build());

        rotationService.cancelRemindersForTask(taskId);
        rotationService.scheduleRemindersForAssignment(task, member.getId());

        activityService.record(householdId, taskId, userId, TaskActivityType.TASK_CLAIMED,
                Map.of("title", task.getTitle(), "assigneeName", user.getFullName()));

        List<UUID> recipients = activeMemberUserIds(householdId);
        realtimeService.publishTaskEventAfterCommit(recipients, "TASK_CLAIMED", householdId, taskId);

        return toResponse(task, assignment, userId, now);
    }

    @Override
    @Transactional
    public TaskResponseDTO assignTask(UUID actorId, UUID taskId, UUID targetUserId) {
        HouseholdTask task = taskRepository.findByIdForUpdate(taskId)
                .orElseThrow(() -> new TaskNotFoundException("Task not found."));
        UUID householdId = task.getHousehold().getId();
        HouseholdMember actorMember = memberRepository
                .findByHouseholdIdAndUserIdAndMembershipStatus(householdId, actorId, MembershipStatus.ACTIVE)
                .orElseThrow(() -> new ForbiddenException("NOT_HOUSEHOLD_MEMBER", "You do not have access to this task."));

        if (task.getStatus() == TaskStatus.COMPLETED || task.getStatus() == TaskStatus.CANCELLED) {
            throw new BadRequestException("TASK_CLOSED", "Completed or cancelled tasks cannot be reassigned.");
        }

        boolean isAdmin = actorMember.getRole() == HouseholdRole.ADMIN;
        if (targetUserId != null && !targetUserId.equals(actorId) && !isAdmin) {
            throw new ForbiddenException("ADMIN_REQUIRED", "Only the household admin can assign tasks to other members.");
        }
        if (targetUserId == null && !isAdmin) {
            throw new ForbiddenException("ADMIN_REQUIRED", "Only the household admin can unassign tasks.");
        }

        Instant now = clock.instant();
        TaskAssignment existing = assignmentRepository.findActiveByTaskIdWithUser(taskId).orElse(null);
        UUID previousAssigneeUserId = null;
        if (existing != null) {
            previousAssigneeUserId = existing.getMembership().getUser().getId();
            if (targetUserId != null && previousAssigneeUserId.equals(targetUserId)) {
                return toResponse(task, existing, actorId, now);
            }
            existing.setStatus(AssignmentStatus.ENDED);
            existing.setEndedAt(now);
            assignmentRepository.saveAndFlush(existing);
        }

        rotationService.cancelRemindersForTask(taskId);
        User actorUser = userRepository.getReferenceById(actorId);
        TaskAssignment nextAssignment = null;

        if (targetUserId == null) {
            activityService.record(householdId, taskId, actorId, TaskActivityType.TASK_UNASSIGNED,
                    Map.of("title", task.getTitle()));
        } else {
            HouseholdMember targetMember = memberRepository
                    .findByHouseholdIdAndUserIdAndMembershipStatus(householdId, targetUserId, MembershipStatus.ACTIVE)
                    .orElseThrow(() -> new ResourceNotFoundException("MEMBER_NOT_FOUND", "Target member is not active in this household."));

            AssignmentType assignType = targetUserId.equals(actorId)
                    ? AssignmentType.SELF_ASSIGNED
                    : (existing != null ? AssignmentType.REASSIGNED : AssignmentType.MANUAL);

            nextAssignment = assignmentRepository.saveAndFlush(TaskAssignment.builder()
                    .task(task)
                    .membership(targetMember)
                    .assignedBy(actorUser)
                    .assignmentType(assignType)
                    .assignedAt(now)
                    .status(AssignmentStatus.ACTIVE)
                    .build());

            rotationService.scheduleRemindersForAssignment(task, targetMember.getId());

            activityService.record(householdId, taskId, actorId,
                    existing != null ? TaskActivityType.TASK_REASSIGNED : TaskActivityType.TASK_ASSIGNED,
                    Map.of("title", task.getTitle(), "assigneeName", targetMember.getUser().getFullName()));

            if (!targetUserId.equals(actorId)) {
                eventPublisher.publishEvent(NotificationEvent.builder()
                        .recipientId(targetUserId)
                        .actorId(actorId)
                        .type(existing != null ? NotificationType.TASK_REASSIGNED : NotificationType.TASK_ASSIGNED)
                        .category(NotificationCategory.TASKS)
                        .priority(NotificationPriority.NORMAL)
                        .title(existing != null ? "Task reassigned to you" : "New task assigned")
                        .message("You have been assigned " + task.getTitle() + ".")
                        .referenceType(TaskConstants.REF_TASK)
                        .referenceId(taskId)
                        .deduplicationKey("task_assign:" + nextAssignment.getId())
                        .build());
            }
            if (previousAssigneeUserId != null && !previousAssigneeUserId.equals(actorId) && !previousAssigneeUserId.equals(targetUserId)) {
                eventPublisher.publishEvent(NotificationEvent.builder()
                        .recipientId(previousAssigneeUserId)
                        .actorId(actorId)
                        .type(NotificationType.TASK_REASSIGNED)
                        .category(NotificationCategory.TASKS)
                        .priority(NotificationPriority.LOW)
                        .title("Task reassigned")
                        .message(task.getTitle() + " was reassigned to " + targetMember.getUser().getFullName() + ".")
                        .referenceType(TaskConstants.REF_TASK)
                        .referenceId(taskId)
                        .deduplicationKey("task_unassign:" + existing.getId())
                        .build());
            }
        }

        // Cancel any pending swap involving this task because assignment changed
        swapRepository.findByHouseholdIdAndStatus(householdId, com.flatsync.taskswap.enums.TaskSwapStatus.PENDING)
                .stream()
                .filter(s -> s.getOfferedTask().getId().equals(taskId) || s.getRequestedTask().getId().equals(taskId))
                .forEach(s -> {
                    s.setStatus(com.flatsync.taskswap.enums.TaskSwapStatus.CANCELLED);
                    s.setRespondedAt(now);
                    swapRepository.save(s);
                });

        realtimeService.publishTaskEventAfterCommit(activeMemberUserIds(householdId), "TASK_REASSIGNED", householdId, taskId);
        return toResponse(task, nextAssignment, actorId, now);
    }

    private List<UUID> activeMemberUserIds(UUID householdId) {
        return memberRepository.findActiveByHouseholdIdWithUser(householdId).stream()
                .map(m -> m.getUser().getId())
                .toList();
    }

    private TaskResponseDTO toResponse(HouseholdTask task, TaskAssignment active, UUID viewerId, Instant now) {
        Map<UUID, String> avatars = new HashMap<>();
        if (active != null) {
            UUID uid = active.getMembership().getUser().getId();
            userProfileRepository.findAllByUserIdInWithUser(List.of(uid)).stream()
                    .filter(p -> p.getProfileImageKey() != null && !p.getProfileImageKey().isBlank())
                    .findFirst()
                    .ifPresent(p -> avatars.put(uid, "/api/v1/files/avatars/" + p.getProfileImageKey()));
        }
        return taskMapper.toDTO(task, active, viewerId, avatars, swapRepository.existsPendingForTask(task.getId()), now);
    }
}
