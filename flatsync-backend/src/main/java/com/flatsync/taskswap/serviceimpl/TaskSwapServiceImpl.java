package com.flatsync.taskswap.serviceimpl;

import com.flatsync.authentication.exception.ConflictException;
import com.flatsync.exception.BadRequestException;
import com.flatsync.exception.ForbiddenException;
import com.flatsync.household.entity.HouseholdMember;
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
import com.flatsync.task.exception.TaskNotFoundException;
import com.flatsync.task.repository.HouseholdTaskRepository;
import com.flatsync.task.repository.TaskAssignmentRepository;
import com.flatsync.task.service.TaskActivityService;
import com.flatsync.task.service.TaskRealtimeService;
import com.flatsync.taskrotation.service.TaskRotationService;
import com.flatsync.taskswap.constants.TaskSwapConstants;
import com.flatsync.taskswap.entity.TaskSwapRequest;
import com.flatsync.taskswap.enums.TaskSwapStatus;
import com.flatsync.taskswap.exception.TaskSwapNotFoundException;
import com.flatsync.taskswap.repository.TaskSwapRequestRepository;
import com.flatsync.taskswap.requestdtos.CreateTaskSwapRequestDTO;
import com.flatsync.taskswap.responsedtos.TaskSwapResponseDTO;
import com.flatsync.taskswap.service.TaskSwapService;
import com.flatsync.taskswap.validator.TaskSwapValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TaskSwapServiceImpl implements TaskSwapService {

    private final TaskSwapRequestRepository swapRepository;
    private final HouseholdTaskRepository taskRepository;
    private final TaskAssignmentRepository assignmentRepository;
    private final HouseholdMemberRepository memberRepository;
    private final UserProfileRepository userProfileRepository;
    private final TaskSwapValidator swapValidator;
    private final TaskRotationService rotationService;
    private final TaskActivityService activityService;
    private final TaskRealtimeService realtimeService;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    @Override
    @Transactional
    public TaskSwapResponseDTO createSwap(UUID userId, CreateTaskSwapRequestDTO request) {
        HouseholdMember myMember = memberRepository.findActiveByUserId(userId)
                .orElseThrow(() -> new BadRequestException("NO_ACTIVE_HOUSEHOLD", "Join or create a household first."));
        UUID hid = myMember.getHousehold().getId();

        // Lock both tasks in strict deterministic UUID order to prevent deadlocks
        UUID id1 = request.getOfferedTaskId().compareTo(request.getRequestedTaskId()) < 0
                ? request.getOfferedTaskId() : request.getRequestedTaskId();
        UUID id2 = id1.equals(request.getOfferedTaskId())
                ? request.getRequestedTaskId() : request.getOfferedTaskId();

        if (id1.equals(id2)) {
            throw new BadRequestException("SAME_TASK_SWAP", "Choose two different tasks to swap.");
        }

        HouseholdTask locked1 = taskRepository.findByIdForUpdate(id1)
                .orElseThrow(() -> new TaskNotFoundException("Task not found."));
        HouseholdTask locked2 = taskRepository.findByIdForUpdate(id2)
                .orElseThrow(() -> new TaskNotFoundException("Task not found."));
        HouseholdTask offered = locked1.getId().equals(request.getOfferedTaskId()) ? locked1 : locked2;
        HouseholdTask requested = offered == locked1 ? locked2 : locked1;

        if (!offered.getHousehold().getId().equals(hid) || !requested.getHousehold().getId().equals(hid)) {
            throw new ForbiddenException("CROSS_HOUSEHOLD_FORBIDDEN", "Both tasks must belong to your household.");
        }

        swapValidator.validateTaskEligible(offered, "Your task");
        swapValidator.validateTaskEligible(requested, "Requested task");

        TaskAssignment offeredAssign = assignmentRepository.findActiveByTaskIdWithUser(offered.getId())
                .orElseThrow(() -> new BadRequestException("TASK_UNASSIGNED", "Your offered task must be assigned to you."));
        TaskAssignment requestedAssign = assignmentRepository.findActiveByTaskIdWithUser(requested.getId())
                .orElseThrow(() -> new BadRequestException("TASK_UNASSIGNED", "The requested task must have an active assignee."));

        if (!offeredAssign.getMembership().getUser().getId().equals(userId)) {
            throw new ForbiddenException("NOT_YOUR_TASK", "You can only offer your own assigned task for swap.");
        }
        UUID recipientId = requestedAssign.getMembership().getUser().getId();
        swapValidator.validateDifferentTasksAndUsers(offered.getId(), requested.getId(), userId, recipientId);

        if (requestedAssign.getMembership().getMembershipStatus() != MembershipStatus.ACTIVE) {
            throw new BadRequestException("MEMBER_INACTIVE", "Recipient is no longer an active member.");
        }
        if (swapRepository.existsPendingForTask(offered.getId()) || swapRepository.existsPendingForTask(requested.getId())) {
            throw new ConflictException("SWAP_CONFLICT", "One of these tasks already has a pending swap request.");
        }

        Instant now = clock.instant();
        String msg = request.getMessage() != null && !request.getMessage().isBlank() ? request.getMessage().trim() : null;
        TaskSwapRequest swap = swapRepository.saveAndFlush(TaskSwapRequest.builder()
                .household(myMember.getHousehold())
                .requester(myMember.getUser())
                .recipient(requestedAssign.getMembership().getUser())
                .offeredTask(offered)
                .requestedTask(requested)
                .message(msg)
                .status(TaskSwapStatus.PENDING)
                .expiresAt(now.plus(Duration.ofHours(TaskSwapConstants.DEFAULT_EXPIRY_HOURS)))
                .build());

        eventPublisher.publishEvent(NotificationEvent.builder()
                .recipientId(recipientId)
                .actorId(userId)
                .type(NotificationType.TASK_SWAP_REQUESTED)
                .category(NotificationCategory.TASKS)
                .priority(NotificationPriority.HIGH)
                .title("Task swap requested")
                .message(myMember.getUser().getFullName() + " wants to swap \"" + offered.getTitle() + "\" for \"" + requested.getTitle() + "\".")
                .referenceType(TaskConstants.REF_TASK_SWAP)
                .referenceId(swap.getId())
                .deduplicationKey("task_swap_req:" + swap.getId())
                .build());

        realtimeService.publishTaskEventAfterCommit(List.of(userId, recipientId), "SWAP_REQUESTED", hid, offered.getId());
        return toDTO(swap, userId, loadAvatars(Set.of(userId, recipientId)));
    }

    @Override
    @Transactional(readOnly = true)
    public List<TaskSwapResponseDTO> listSwaps(UUID userId) {
        HouseholdMember myMember = memberRepository.findActiveByUserId(userId).orElse(null);
        if (myMember == null) return List.of();
        List<TaskSwapRequest> list = swapRepository.findForUserInHousehold(myMember.getHousehold().getId(), userId);
        Set<UUID> uids = new HashSet<>();
        list.forEach(s -> { uids.add(s.getRequester().getId()); uids.add(s.getRecipient().getId()); });
        Map<UUID, String> avatars = loadAvatars(uids);
        return list.stream().map(s -> toDTO(s, userId, avatars)).toList();
    }

    @Override
    @Transactional
    public TaskSwapResponseDTO acceptSwap(UUID userId, UUID swapId) {
        TaskSwapRequest swap = swapRepository.findByIdForUpdate(swapId)
                .orElseThrow(() -> new TaskSwapNotFoundException("Swap request not found."));
        if (!swap.getRecipient().getId().equals(userId)) {
            throw new ForbiddenException("FORBIDDEN", "Only the recipient can accept this swap request.");
        }
        if (swap.getStatus() != TaskSwapStatus.PENDING) {
            throw new ConflictException("INVALID_STATE", "This swap request is no longer pending.");
        }
        Instant now = clock.instant();
        if (!swap.getExpiresAt().isAfter(now)) {
            swap.setStatus(TaskSwapStatus.EXPIRED);
            swap.setRespondedAt(now);
            swapRepository.saveAndFlush(swap);
            throw new BadRequestException("SWAP_EXPIRED", "This swap request has expired.");
        }

        UUID hid = swap.getHousehold().getId();
        UUID id1 = swap.getOfferedTask().getId().compareTo(swap.getRequestedTask().getId()) < 0
                ? swap.getOfferedTask().getId() : swap.getRequestedTask().getId();
        UUID id2 = id1.equals(swap.getOfferedTask().getId())
                ? swap.getRequestedTask().getId() : swap.getOfferedTask().getId();

        HouseholdTask locked1 = taskRepository.findByIdForUpdate(id1)
                .orElseThrow(() -> new TaskNotFoundException("Task not found."));
        HouseholdTask locked2 = taskRepository.findByIdForUpdate(id2)
                .orElseThrow(() -> new TaskNotFoundException("Task not found."));
        HouseholdTask offered = locked1.getId().equals(swap.getOfferedTask().getId()) ? locked1 : locked2;
        HouseholdTask requested = offered == locked1 ? locked2 : locked1;

        swapValidator.validateTaskEligible(offered, "Offered task");
        swapValidator.validateTaskEligible(requested, "Requested task");

        HouseholdMember reqMember = memberRepository
                .findByHouseholdIdAndUserIdAndMembershipStatus(hid, swap.getRequester().getId(), MembershipStatus.ACTIVE)
                .orElseThrow(() -> new BadRequestException("MEMBER_INACTIVE", "Requester is no longer active in this household."));
        HouseholdMember recMember = memberRepository
                .findByHouseholdIdAndUserIdAndMembershipStatus(hid, swap.getRecipient().getId(), MembershipStatus.ACTIVE)
                .orElseThrow(() -> new BadRequestException("MEMBER_INACTIVE", "You are no longer active in this household."));

        TaskAssignment offeredAssign = assignmentRepository.findActiveByTaskIdWithUser(offered.getId())
                .orElseThrow(() -> new ConflictException("STALE_ASSIGNMENT", "Task assignments have changed."));
        TaskAssignment requestedAssign = assignmentRepository.findActiveByTaskIdWithUser(requested.getId())
                .orElseThrow(() -> new ConflictException("STALE_ASSIGNMENT", "Task assignments have changed."));

        if (!offeredAssign.getMembership().getUser().getId().equals(reqMember.getUser().getId())
                || !requestedAssign.getMembership().getUser().getId().equals(recMember.getUser().getId())) {
            swap.setStatus(TaskSwapStatus.CANCELLED);
            swap.setRespondedAt(now);
            swapRepository.saveAndFlush(swap);
            throw new ConflictException("STALE_ASSIGNMENT", "Task assignments changed since this swap was requested.");
        }

        // End both old assignments and swap cleanly (rotation schedules & due dates remain untouched!)
        offeredAssign.setStatus(AssignmentStatus.ENDED);
        offeredAssign.setEndedAt(now);
        assignmentRepository.saveAndFlush(offeredAssign);

        requestedAssign.setStatus(AssignmentStatus.ENDED);
        requestedAssign.setEndedAt(now);
        assignmentRepository.saveAndFlush(requestedAssign);

        assignmentRepository.saveAndFlush(TaskAssignment.builder()
                .task(offered)
                .membership(recMember)
                .assignedBy(recMember.getUser())
                .assignmentType(AssignmentType.SWAP)
                .assignedAt(now)
                .status(AssignmentStatus.ACTIVE)
                .build());
        assignmentRepository.saveAndFlush(TaskAssignment.builder()
                .task(requested)
                .membership(reqMember)
                .assignedBy(recMember.getUser())
                .assignmentType(AssignmentType.SWAP)
                .assignedAt(now)
                .status(AssignmentStatus.ACTIVE)
                .build());

        rotationService.cancelRemindersForTask(offered.getId());
        rotationService.cancelRemindersForTask(requested.getId());
        rotationService.scheduleRemindersForAssignment(offered, recMember.getId());
        rotationService.scheduleRemindersForAssignment(requested, reqMember.getId());

        swap.setStatus(TaskSwapStatus.ACCEPTED);
        swap.setRespondedAt(now);
        swapRepository.saveAndFlush(swap);

        activityService.record(hid, offered.getId(), userId, TaskActivityType.TASK_SWAPPED,
                Map.of("title", offered.getTitle(), "swappedWith", requested.getTitle()));
        activityService.record(hid, requested.getId(), userId, TaskActivityType.TASK_SWAPPED,
                Map.of("title", requested.getTitle(), "swappedWith", offered.getTitle()));

        eventPublisher.publishEvent(NotificationEvent.builder()
                .recipientId(reqMember.getUser().getId())
                .actorId(userId)
                .type(NotificationType.TASK_SWAP_ACCEPTED)
                .category(NotificationCategory.TASKS)
                .priority(NotificationPriority.NORMAL)
                .title("Task swap accepted")
                .message(recMember.getUser().getFullName() + " accepted your swap for \"" + requested.getTitle() + "\".")
                .referenceType(TaskConstants.REF_TASK_SWAP)
                .referenceId(swap.getId())
                .deduplicationKey("task_swap_acc:" + swap.getId())
                .build());

        realtimeService.publishTaskEventAfterCommit(
                List.of(reqMember.getUser().getId(), recMember.getUser().getId()),
                "SWAP_ACCEPTED", hid, offered.getId());

        return toDTO(swap, userId, loadAvatars(Set.of(reqMember.getUser().getId(), recMember.getUser().getId())));
    }

    @Override
    @Transactional
    public TaskSwapResponseDTO rejectSwap(UUID userId, UUID swapId) {
        TaskSwapRequest swap = swapRepository.findByIdForUpdate(swapId)
                .orElseThrow(() -> new TaskSwapNotFoundException("Swap request not found."));
        if (!swap.getRecipient().getId().equals(userId)) {
            throw new ForbiddenException("FORBIDDEN", "Only the recipient can decline this swap request.");
        }
        if (swap.getStatus() != TaskSwapStatus.PENDING) {
            throw new ConflictException("INVALID_STATE", "This swap request is no longer pending.");
        }
        swap.setStatus(TaskSwapStatus.REJECTED);
        swap.setRespondedAt(clock.instant());
        swap = swapRepository.saveAndFlush(swap);

        eventPublisher.publishEvent(NotificationEvent.builder()
                .recipientId(swap.getRequester().getId())
                .actorId(userId)
                .type(NotificationType.TASK_SWAP_REJECTED)
                .category(NotificationCategory.TASKS)
                .priority(NotificationPriority.NORMAL)
                .title("Task swap declined")
                .message(swap.getRecipient().getFullName() + " declined your task swap request.")
                .referenceType(TaskConstants.REF_TASK_SWAP)
                .referenceId(swap.getId())
                .deduplicationKey("task_swap_rej:" + swap.getId())
                .build());

        realtimeService.publishTaskEventAfterCommit(
                List.of(swap.getRequester().getId(), userId), "SWAP_REJECTED", swap.getHousehold().getId(), null);

        return toDTO(swap, userId, loadAvatars(Set.of(swap.getRequester().getId(), userId)));
    }

    @Override
    @Transactional
    public TaskSwapResponseDTO cancelSwap(UUID userId, UUID swapId) {
        TaskSwapRequest swap = swapRepository.findByIdForUpdate(swapId)
                .orElseThrow(() -> new TaskSwapNotFoundException("Swap request not found."));
        if (!swap.getRequester().getId().equals(userId)) {
            throw new ForbiddenException("FORBIDDEN", "Only the requester can cancel this swap request.");
        }
        if (swap.getStatus() != TaskSwapStatus.PENDING) {
            throw new ConflictException("INVALID_STATE", "This swap request is no longer pending.");
        }
        swap.setStatus(TaskSwapStatus.CANCELLED);
        swap.setRespondedAt(clock.instant());
        swap = swapRepository.saveAndFlush(swap);

        eventPublisher.publishEvent(NotificationEvent.builder()
                .recipientId(swap.getRecipient().getId())
                .actorId(userId)
                .type(NotificationType.TASK_SWAP_CANCELLED)
                .category(NotificationCategory.TASKS)
                .priority(NotificationPriority.LOW)
                .title("Task swap cancelled")
                .message(swap.getRequester().getFullName() + " cancelled their swap request.")
                .referenceType(TaskConstants.REF_TASK_SWAP)
                .referenceId(swap.getId())
                .deduplicationKey("task_swap_can:" + swap.getId())
                .build());

        realtimeService.publishTaskEventAfterCommit(
                List.of(userId, swap.getRecipient().getId()), "SWAP_CANCELLED", swap.getHousehold().getId(), null);

        return toDTO(swap, userId, loadAvatars(Set.of(userId, swap.getRecipient().getId())));
    }

    @Override
    @Transactional
    public int expireStaleSwaps() {
        return swapRepository.expireStalePendingSwaps(clock.instant());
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

    private TaskSwapResponseDTO toDTO(TaskSwapRequest s, UUID viewerId, Map<UUID, String> avatars) {
        return TaskSwapResponseDTO.builder()
                .id(s.getId())
                .householdId(s.getHousehold().getId())
                .requesterId(s.getRequester().getId())
                .requesterName(s.getRequester().getFullName())
                .requesterAvatarUrl(avatars.get(s.getRequester().getId()))
                .recipientId(s.getRecipient().getId())
                .recipientName(s.getRecipient().getFullName())
                .recipientAvatarUrl(avatars.get(s.getRecipient().getId()))
                .offeredTaskId(s.getOfferedTask().getId())
                .offeredTaskTitle(s.getOfferedTask().getTitle())
                .offeredTaskDueAt(s.getOfferedTask().getDueAt())
                .requestedTaskId(s.getRequestedTask().getId())
                .requestedTaskTitle(s.getRequestedTask().getTitle())
                .requestedTaskDueAt(s.getRequestedTask().getDueAt())
                .message(s.getMessage())
                .status(s.getStatus())
                .incoming(s.getRecipient().getId().equals(viewerId))
                .expiresAt(s.getExpiresAt())
                .respondedAt(s.getRespondedAt())
                .createdAt(s.getCreatedAt())
                .build();
    }
}
