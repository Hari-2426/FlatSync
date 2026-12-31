package com.flatsync.task.serviceimpl;

import com.flatsync.exception.ForbiddenException;
import com.flatsync.household.entity.Household;
import com.flatsync.household.enums.MembershipStatus;
import com.flatsync.household.repository.HouseholdMemberRepository;
import com.flatsync.household.repository.HouseholdRepository;
import com.flatsync.profile.entity.UserProfile;
import com.flatsync.profile.repository.UserProfileRepository;
import com.flatsync.task.entity.HouseholdTask;
import com.flatsync.task.entity.TaskActivity;
import com.flatsync.task.enums.TaskActivityType;
import com.flatsync.task.exception.TaskNotFoundException;
import com.flatsync.task.repository.HouseholdTaskRepository;
import com.flatsync.task.repository.TaskActivityRepository;
import com.flatsync.task.responsedtos.TaskActivityResponseDTO;
import com.flatsync.task.service.TaskActivityService;
import com.flatsync.user.entity.User;
import com.flatsync.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TaskActivityServiceImpl implements TaskActivityService {

    private final TaskActivityRepository activityRepository;
    private final HouseholdRepository householdRepository;
    private final HouseholdTaskRepository taskRepository;
    private final HouseholdMemberRepository memberRepository;
    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;

    @Override
    @Transactional
    public void record(UUID householdId, UUID taskId, UUID actorId, TaskActivityType type, Map<String, Object> metadata) {
        Household h = householdRepository.getReferenceById(householdId);
        HouseholdTask t = taskRepository.getReferenceById(taskId);
        User actor = actorId != null ? userRepository.getReferenceById(actorId) : null;
        activityRepository.save(TaskActivity.builder()
                .household(h)
                .task(t)
                .actor(actor)
                .activityType(type)
                .metadata(metadata != null ? new HashMap<>(metadata) : new HashMap<>())
                .build());
    }

    @Override
    @Transactional(readOnly = true)
    public List<TaskActivityResponseDTO> getTaskActivities(UUID userId, UUID taskId, int limit) {
        HouseholdTask task = taskRepository.findByIdWithDetails(taskId)
                .orElseThrow(() -> new TaskNotFoundException("Task not found."));
        memberRepository.findByHouseholdIdAndUserIdAndMembershipStatus(
                task.getHousehold().getId(), userId, MembershipStatus.ACTIVE)
                .orElseThrow(() -> new ForbiddenException("NOT_HOUSEHOLD_MEMBER", "You do not have access to this task."));
        List<TaskActivity> list = activityRepository.findByTaskIdWithActor(
                taskId, PageRequest.of(0, Math.min(Math.max(limit, 1), 50)));
        return mapWithAvatars(list);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TaskActivityResponseDTO> getHouseholdActivities(UUID userId, UUID householdId, int limit) {
        memberRepository.findByHouseholdIdAndUserIdAndMembershipStatus(
                householdId, userId, MembershipStatus.ACTIVE)
                .orElseThrow(() -> new ForbiddenException("NOT_HOUSEHOLD_MEMBER", "You do not have access to this household."));
        List<TaskActivity> list = activityRepository.findByHouseholdIdWithActor(
                householdId, PageRequest.of(0, Math.min(Math.max(limit, 1), 50)));
        return mapWithAvatars(list);
    }

    private List<TaskActivityResponseDTO> mapWithAvatars(List<TaskActivity> list) {
        List<UUID> actorIds = list.stream()
                .map(a -> a.getActor() != null ? a.getActor().getId() : null)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        Map<UUID, String> avatars = new HashMap<>();
        if (!actorIds.isEmpty()) {
            for (UserProfile p : userProfileRepository.findAllByUserIdInWithUser(actorIds)) {
                if (p.getProfileImageKey() != null && !p.getProfileImageKey().isBlank()) {
                    avatars.put(p.getUser().getId(), "/api/v1/files/avatars/" + p.getProfileImageKey());
                }
            }
        }
        return list.stream().map(a -> {
            String actorName = a.getActor() != null ? a.getActor().getFullName() : "System";
            UUID actorId = a.getActor() != null ? a.getActor().getId() : null;
            return TaskActivityResponseDTO.builder()
                    .id(a.getId())
                    .taskId(a.getTask().getId())
                    .taskTitle(a.getMetadata() != null && a.getMetadata().get("title") != null
                            ? String.valueOf(a.getMetadata().get("title")) : null)
                    .actorId(actorId)
                    .actorName(actorName)
                    .actorAvatarUrl(actorId != null ? avatars.get(actorId) : null)
                    .activityType(a.getActivityType())
                    .description(formatDescription(actorName, a.getActivityType(), a.getMetadata()))
                    .metadata(a.getMetadata())
                    .createdAt(a.getCreatedAt())
                    .build();
        }).toList();
    }

    private String formatDescription(String actorName, TaskActivityType type, Map<String, Object> meta) {
        String assignee = meta != null && meta.get("assigneeName") != null ? String.valueOf(meta.get("assigneeName")) : "";
        return switch (type) {
            case TASK_CREATED -> actorName + " created this task.";
            case TASK_UPDATED -> actorName + " updated task details.";
            case TASK_ASSIGNED -> assignee.isEmpty() ? actorName + " assigned this task." : actorName + " assigned this task to " + assignee + ".";
            case TASK_CLAIMED -> actorName + " claimed this task.";
            case TASK_REASSIGNED -> assignee.isEmpty() ? actorName + " reassigned this task." : actorName + " reassigned this task to " + assignee + ".";
            case TASK_UNASSIGNED -> actorName + " marked this task as unassigned.";
            case TASK_STARTED -> actorName + " started working on this task.";
            case TASK_COMPLETED -> actorName + " marked this task as completed.";
            case TASK_REOPENED -> actorName + " reopened this task.";
            case TASK_CANCELLED -> actorName + " cancelled this task.";
            case TASK_DELETED -> actorName + " deleted this task.";
            case TASK_SWAPPED -> actorName + " completed a task swap.";
            case TASK_SCHEDULE_CREATED -> actorName + " configured a recurring schedule.";
            case TASK_SCHEDULE_UPDATED -> actorName + " updated the recurring schedule.";
            case TASK_SCHEDULE_PAUSED -> actorName + " paused the recurring schedule.";
            case TASK_SCHEDULE_RESUMED -> actorName + " resumed the recurring schedule.";
            case TASK_SCHEDULE_ENDED -> actorName + " ended the recurring schedule.";
            case MEMBER_DEPARTED_REASSIGNED -> "Task was updated after a member left the household.";
        };
    }
}
