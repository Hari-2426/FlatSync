package com.flatsync.household.serviceimpl;

import com.flatsync.exception.BadRequestException;
import com.flatsync.exception.ForbiddenException;
import com.flatsync.household.constants.HouseholdConstants;
import com.flatsync.household.entity.Household;
import com.flatsync.household.entity.HouseholdActivity;
import com.flatsync.household.enums.HouseholdActivityType;
import com.flatsync.household.enums.MembershipStatus;
import com.flatsync.household.repository.HouseholdActivityRepository;
import com.flatsync.household.repository.HouseholdMemberRepository;
import com.flatsync.household.repository.HouseholdRepository;
import com.flatsync.household.responsedtos.HouseholdActivityPageResponseDTO;
import com.flatsync.household.responsedtos.HouseholdActivityResponseDTO;
import com.flatsync.household.service.HouseholdActivityService;
import com.flatsync.profile.entity.UserProfile;
import com.flatsync.profile.repository.UserProfileRepository;
import com.flatsync.user.entity.User;
import com.flatsync.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class HouseholdActivityServiceImpl implements HouseholdActivityService {

    private final HouseholdActivityRepository activityRepository;
    private final HouseholdRepository householdRepository;
    private final HouseholdMemberRepository memberRepository;
    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;

    @Override
    @Transactional
    public void record(UUID householdId, UUID actorId, HouseholdActivityType type, UUID referenceId, Map<String, Object> metadata) {
        Household h = householdRepository.getReferenceById(householdId);
        User actor = actorId != null ? userRepository.getReferenceById(actorId) : null;
        activityRepository.save(HouseholdActivity.builder()
                .household(h)
                .actor(actor)
                .activityType(type)
                .referenceId(referenceId)
                .metadata(metadata != null ? new HashMap<>(metadata) : new HashMap<>())
                .build());
    }

    @Override
    @Transactional(readOnly = true)
    public HouseholdActivityPageResponseDTO getFeed(UUID userId, UUID householdId, String cursor, Integer limit) {
        memberRepository.findByHouseholdIdAndUserIdAndMembershipStatus(householdId, userId, MembershipStatus.ACTIVE)
                .orElseThrow(() -> new ForbiddenException("NOT_HOUSEHOLD_MEMBER", "You do not have access to this household."));

        int size = limit == null || limit < 1
                ? HouseholdConstants.DEFAULT_ACTIVITY_LIMIT
                : Math.min(limit, HouseholdConstants.MAX_ACTIVITY_LIMIT);

        Instant cursorTime = null;
        UUID cursorId = null;
        if (cursor != null && !cursor.isBlank()) {
            try {
                String decoded = new String(Base64.getUrlDecoder().decode(cursor.trim()), StandardCharsets.UTF_8);
                int sep = decoded.indexOf('|');
                cursorTime = Instant.parse(decoded.substring(0, sep));
                cursorId = UUID.fromString(decoded.substring(sep + 1));
            } catch (Exception ex) {
                throw new BadRequestException("INVALID_CURSOR", "Invalid pagination cursor.");
            }
        }

        List<HouseholdActivity> rows = activityRepository.findFeed(householdId, cursorTime, cursorId, PageRequest.of(0, size + 1));
        boolean hasMore = rows.size() > size;
        List<HouseholdActivity> slice = hasMore ? new ArrayList<>(rows.subList(0, size)) : rows;

        List<UUID> actorIds = slice.stream()
                .map(HouseholdActivity::getActor)
                .filter(Objects::nonNull)
                .map(User::getId)
                .distinct()
                .toList();
        Map<UUID, UserProfile> profileMap = new HashMap<>();
        if (!actorIds.isEmpty()) {
            userProfileRepository.findAllByUserIdInWithUser(actorIds)
                    .forEach(p -> profileMap.put(p.getUser().getId(), p));
        }

        List<HouseholdActivityResponseDTO> items = slice.stream().map(a -> {
            String actorName = a.getActor() != null ? a.getActor().getFullName() : "FlatSync";
            String avatarUrl = null;
            if (a.getActor() != null) {
                UserProfile p = profileMap.get(a.getActor().getId());
                if (p != null && p.getProfileImageKey() != null && !p.getProfileImageKey().isBlank()) {
                    avatarUrl = "/api/v1/files/avatars/" + p.getProfileImageKey();
                }
            }
            return HouseholdActivityResponseDTO.builder()
                    .id(a.getId())
                    .activityType(a.getActivityType())
                    .actorName(actorName)
                    .actorAvatarUrl(avatarUrl)
                    .description(formatDescription(a, actorName))
                    .referenceId(a.getReferenceId())
                    .metadata(a.getMetadata())
                    .createdAt(a.getCreatedAt())
                    .build();
        }).toList();

        String nextCursor = null;
        if (hasMore && !slice.isEmpty()) {
            HouseholdActivity last = slice.get(slice.size() - 1);
            nextCursor = Base64.getUrlEncoder().withoutPadding()
                    .encodeToString((last.getCreatedAt() + "|" + last.getId()).getBytes(StandardCharsets.UTF_8));
        }

        return HouseholdActivityPageResponseDTO.builder()
                .items(items)
                .nextCursor(nextCursor)
                .hasMore(hasMore)
                .build();
    }

    private String formatDescription(HouseholdActivity a, String actor) {
        Map<String, Object> m = a.getMetadata() != null ? a.getMetadata() : Map.of();
        String target = m.get("memberName") != null ? String.valueOf(m.get("memberName")) : "A member";
        return switch (a.getActivityType()) {
            case HOUSEHOLD_CREATED -> actor + " created the household.";
            case HOUSEHOLD_UPDATED -> actor + " updated household details.";
            case HOUSEHOLD_ARCHIVED -> actor + " archived the household.";
            case LISTING_LINKED -> actor + " linked a property listing.";
            case LISTING_UNLINKED -> actor + " unlinked the property listing.";
            case MEMBER_JOINED -> actor + " joined the flat.";
            case MEMBER_LEFT -> actor + " left the flat.";
            case MEMBER_REMOVED -> actor + " removed " + target + " from the flat.";
            case RULES_UPDATED -> actor + " updated the house rules.";
            case ADMIN_TRANSFER_REQUESTED -> actor + " requested to transfer administration to " + target + ".";
            case ADMIN_TRANSFERRED -> "Administration was transferred to " + target + ".";
        };
    }
}
