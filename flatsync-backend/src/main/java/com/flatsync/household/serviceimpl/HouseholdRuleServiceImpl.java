package com.flatsync.household.serviceimpl;

import com.flatsync.exception.ForbiddenException;
import com.flatsync.household.constants.HouseholdConstants;
import com.flatsync.household.entity.Household;
import com.flatsync.household.entity.HouseholdMember;
import com.flatsync.household.entity.HouseholdRule;
import com.flatsync.household.enums.HouseholdActivityType;
import com.flatsync.household.enums.HouseholdRole;
import com.flatsync.household.enums.HouseholdRuleType;
import com.flatsync.household.enums.MembershipStatus;
import com.flatsync.household.exception.HouseholdNotFoundException;
import com.flatsync.household.repository.HouseholdMemberRepository;
import com.flatsync.household.repository.HouseholdRepository;
import com.flatsync.household.repository.HouseholdRuleRepository;
import com.flatsync.household.requestdtos.UpdateHouseholdRuleRequestDTO;
import com.flatsync.household.responsedtos.HouseholdRuleResponseDTO;
import com.flatsync.household.service.HouseholdActivityService;
import com.flatsync.household.service.HouseholdRuleService;
import com.flatsync.household.validator.HouseholdValidator;
import com.flatsync.listing.entity.FlatListing;
import com.flatsync.listing.entity.FlatListingRevision;
import com.flatsync.listing.entity.ListingPreference;
import com.flatsync.listing.repository.ListingRevisionRepository;
import com.flatsync.notification.enums.NotificationCategory;
import com.flatsync.notification.enums.NotificationPriority;
import com.flatsync.notification.enums.NotificationType;
import com.flatsync.notification.event.NotificationEvent;
import com.flatsync.user.entity.User;
import com.flatsync.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class HouseholdRuleServiceImpl implements HouseholdRuleService {

    private final HouseholdRuleRepository ruleRepository;
    private final HouseholdRepository householdRepository;
    private final HouseholdMemberRepository memberRepository;
    private final ListingRevisionRepository listingRevisionRepository;
    private final UserRepository userRepository;
    private final HouseholdActivityService activityService;
    private final HouseholdValidator validator;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    @Transactional(readOnly = true)
    public List<HouseholdRuleResponseDTO> getRules(UUID userId, UUID householdId) {
        memberRepository.findByHouseholdIdAndUserIdAndMembershipStatus(householdId, userId, MembershipStatus.ACTIVE)
                .orElseThrow(() -> new ForbiddenException("NOT_HOUSEHOLD_MEMBER", "You do not have access to this household."));
        return ruleRepository.findAllByHouseholdIdOrderByRuleTypeAscCreatedAtAsc(householdId)
                .stream().map(this::toDTO).toList();
    }

    @Override
    @Transactional
    public List<HouseholdRuleResponseDTO> replaceRules(UUID adminId, UUID householdId, UpdateHouseholdRuleRequestDTO request) {
        HouseholdMember admin = memberRepository
                .findByHouseholdIdAndUserIdAndMembershipStatus(householdId, adminId, MembershipStatus.ACTIVE)
                .filter(m -> m.getRole() == HouseholdRole.ADMIN)
                .orElseThrow(() -> new ForbiddenException("ADMIN_REQUIRED", "Only the household admin can update house rules."));

        Household household = householdRepository.findById(householdId)
                .orElseThrow(() -> new HouseholdNotFoundException("Household not found."));
        User creator = userRepository.getReferenceById(adminId);

        ruleRepository.deleteAllByHouseholdId(householdId);
        List<HouseholdRule> toSave = new ArrayList<>();
        for (UpdateHouseholdRuleRequestDTO.RuleEntry entry : request.getRules()) {
            toSave.add(HouseholdRule.builder()
                    .household(household)
                    .ruleType(entry.getRuleType())
                    .ruleValue(validator.requireClean(entry.getRuleValue(), "Rule value", 100))
                    .description(validator.cleanOptional(entry.getDescription(), 400))
                    .createdBy(creator)
                    .build());
        }
        List<HouseholdRule> saved = ruleRepository.saveAllAndFlush(toSave);

        activityService.record(householdId, adminId, HouseholdActivityType.RULES_UPDATED, householdId, Map.of());

        long ts = Instant.now().getEpochSecond();
        for (HouseholdMember m : memberRepository.findActiveByHouseholdIdWithUser(householdId)) {
            if (!m.getUser().getId().equals(adminId)) {
                eventPublisher.publishEvent(NotificationEvent.builder()
                        .recipientId(m.getUser().getId())
                        .actorId(adminId)
                        .type(NotificationType.HOUSEHOLD_RULES_UPDATED)
                        .category(NotificationCategory.HOUSEHOLD)
                        .priority(NotificationPriority.NORMAL)
                        .title("House rules updated")
                        .message(admin.getUser().getFullName() + " updated the house rules for " + household.getName() + ".")
                        .referenceType(HouseholdConstants.REF_HOUSEHOLD)
                        .referenceId(householdId)
                        .deduplicationKey("hh_rules:" + householdId + ":" + m.getUser().getId() + ":" + ts)
                        .build());
            }
        }
        return saved.stream().map(this::toDTO).toList();
    }

    @Override
    @Transactional
    public List<HouseholdRuleResponseDTO> importFromLinkedListing(UUID adminId, UUID householdId) {
        memberRepository.findByHouseholdIdAndUserIdAndMembershipStatus(householdId, adminId, MembershipStatus.ACTIVE)
                .filter(m -> m.getRole() == HouseholdRole.ADMIN)
                .orElseThrow(() -> new ForbiddenException("ADMIN_REQUIRED", "Only the household admin can import house rules."));

        Household household = householdRepository.findByIdWithListing(householdId)
                .orElseThrow(() -> new HouseholdNotFoundException("Household not found."));
        FlatListing listing = household.getLinkedListing();
        if (listing == null || listing.getPublishedRevisionId() == null) {
            return getRules(adminId, householdId);
        }
        FlatListingRevision rev = listingRevisionRepository.findFullById(listing.getPublishedRevisionId()).orElse(null);
        if (rev == null || rev.getPreference() == null) {
            return getRules(adminId, householdId);
        }
        ListingPreference p = rev.getPreference();
        List<UpdateHouseholdRuleRequestDTO.RuleEntry> entries = new ArrayList<>();
        if (p.getSmokingPolicy() != null) {
            entries.add(new UpdateHouseholdRuleRequestDTO.RuleEntry(HouseholdRuleType.SMOKING, formatEnum(p.getSmokingPolicy()), null));
        }
        if (p.getDrinkingPolicy() != null) {
            entries.add(new UpdateHouseholdRuleRequestDTO.RuleEntry(HouseholdRuleType.DRINKING, formatEnum(p.getDrinkingPolicy()), null));
        }
        if (p.getFoodPreference() != null) {
            entries.add(new UpdateHouseholdRuleRequestDTO.RuleEntry(HouseholdRuleType.FOOD, formatEnum(p.getFoodPreference()), null));
        }
        if (p.getGuestPolicy() != null) {
            entries.add(new UpdateHouseholdRuleRequestDTO.RuleEntry(HouseholdRuleType.GUESTS, formatEnum(p.getGuestPolicy()), null));
        }
        if (p.getPetPolicy() != null) {
            entries.add(new UpdateHouseholdRuleRequestDTO.RuleEntry(HouseholdRuleType.PETS, formatEnum(p.getPetPolicy()), null));
        }
        if (p.getCleanlinessPreference() != null) {
            entries.add(new UpdateHouseholdRuleRequestDTO.RuleEntry(HouseholdRuleType.CLEANLINESS, formatEnum(p.getCleanlinessPreference()), null));
        }
        if (entries.isEmpty()) {
            return getRules(adminId, householdId);
        }
        return replaceRules(adminId, householdId, new UpdateHouseholdRuleRequestDTO(entries));
    }

    private HouseholdRuleResponseDTO toDTO(HouseholdRule r) {
        return HouseholdRuleResponseDTO.builder()
                .id(r.getId())
                .ruleType(r.getRuleType())
                .ruleValue(r.getRuleValue())
                .description(r.getDescription())
                .updatedAt(r.getUpdatedAt())
                .build();
    }

    private String formatEnum(Object o) {
        String s = String.valueOf(o).toLowerCase().replace('_', ' ');
        return s.isEmpty() ? "" : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
