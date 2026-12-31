package com.flatsync.household;

import com.flatsync.authentication.exception.ConflictException;
import com.flatsync.balance.service.BalanceService;
import com.flatsync.exception.BadRequestException;
import com.flatsync.exception.ForbiddenException;
import com.flatsync.flatmate.repository.FlatmateDiscoveryProfileRepository;
import com.flatsync.household.entity.Household;
import com.flatsync.household.entity.HouseholdMember;
import com.flatsync.household.enums.HouseholdRole;
import com.flatsync.household.enums.HouseholdStatus;
import com.flatsync.household.enums.MembershipStatus;
import com.flatsync.household.repository.HouseholdAdminTransferRepository;
import com.flatsync.household.repository.HouseholdInvitationRepository;
import com.flatsync.household.repository.HouseholdJoinRequestRepository;
import com.flatsync.household.repository.HouseholdMemberRepository;
import com.flatsync.household.repository.HouseholdRepository;
import com.flatsync.household.requestdtos.CreateHouseholdRequestDTO;
import com.flatsync.household.requestdtos.UpdateHouseholdRequestDTO;
import com.flatsync.household.service.HouseholdActivityService;
import com.flatsync.household.service.HouseholdRuleService;
import com.flatsync.household.serviceimpl.HouseholdMemberServiceImpl;
import com.flatsync.household.serviceimpl.HouseholdServiceImpl;
import com.flatsync.household.validator.HouseholdValidator;
import com.flatsync.listing.repository.ListingRepository;
import com.flatsync.listing.repository.ListingRevisionImageRepository;
import com.flatsync.listing.repository.ListingRevisionRepository;
import com.flatsync.profile.repository.UserProfileRepository;
import com.flatsync.user.entity.User;
import com.flatsync.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class HouseholdModuleTest {

    @Mock private HouseholdRepository householdRepository;
    @Mock private HouseholdMemberRepository memberRepository;
    @Mock private HouseholdInvitationRepository invitationRepository;
    @Mock private HouseholdJoinRequestRepository joinRequestRepository;
    @Mock private HouseholdAdminTransferRepository transferRepository;
    @Mock private ListingRepository listingRepository;
    @Mock private ListingRevisionRepository revisionRepository;
    @Mock private ListingRevisionImageRepository revisionImageRepository;
    @Mock private UserRepository userRepository;
    @Mock private UserProfileRepository userProfileRepository;
    @Mock private FlatmateDiscoveryProfileRepository discoveryProfileRepository;
    @Mock private HouseholdRuleService ruleService;
    @Mock private HouseholdActivityService activityService;
    @Mock private BalanceService balanceService;
    @Mock private ApplicationEventPublisher eventPublisher;

    @Test
    void validator_generatesHashedUniqueSecrets() {
        HouseholdValidator v = new HouseholdValidator();
        String t1 = v.generateSecureToken();
        String t2 = v.generateSecureToken();
        assertNotEquals(t1, t2);
        assertEquals(v.hashSecret(t1), v.hashSecret(t1));
        assertNotEquals(v.hashSecret(t1), v.hashSecret(t2));
        assertEquals(9, v.generateReadableCode().length()); // XXXX-XXXX
    }

    @Test
    void createHousehold_preventsDuplicateActiveMembership() {
        HouseholdServiceImpl svc = new HouseholdServiceImpl(
                householdRepository, memberRepository, invitationRepository, joinRequestRepository,
                transferRepository, listingRepository, revisionRepository, revisionImageRepository,
                userRepository, userProfileRepository, discoveryProfileRepository, ruleService,
                activityService, new HouseholdValidator(), balanceService, eventPublisher
        );
        UUID uid = UUID.randomUUID();
        User u = User.builder().fullName("A").build();
        ReflectionTestUtils.setField(u, "id", uid);
        when(userRepository.findByIdForUpdate(uid)).thenReturn(Optional.of(u));
        when(memberRepository.existsByUserIdAndMembershipStatus(uid, MembershipStatus.ACTIVE)).thenReturn(true);

        assertThrows(ConflictException.class, () -> svc.createHousehold(uid,
                CreateHouseholdRequestDTO.builder()
                        .name("Sunrise").city("Bengaluru").locality("BTM").bhkConfiguration("BHK_2").maximumMembers(3).build()));
    }

    @Test
    void updateHousehold_preventsCapacityBelowOccupancy() {
        HouseholdServiceImpl svc = new HouseholdServiceImpl(
                householdRepository, memberRepository, invitationRepository, joinRequestRepository,
                transferRepository, listingRepository, revisionRepository, revisionImageRepository,
                userRepository, userProfileRepository, discoveryProfileRepository, ruleService,
                activityService, new HouseholdValidator(), balanceService, eventPublisher
        );
        UUID hid = UUID.randomUUID(), adminId = UUID.randomUUID();
        Household h = Household.builder().id(hid).status(HouseholdStatus.ACTIVE).maximumMembers(4).build();
        HouseholdMember admin = HouseholdMember.builder().household(h).role(HouseholdRole.ADMIN).membershipStatus(MembershipStatus.ACTIVE).build();
        when(householdRepository.findByIdForUpdate(hid)).thenReturn(Optional.of(h));
        when(memberRepository.findByHouseholdIdAndUserIdAndMembershipStatus(hid, adminId, MembershipStatus.ACTIVE))
                .thenReturn(Optional.of(admin));
        when(memberRepository.countByHouseholdIdAndMembershipStatus(hid, MembershipStatus.ACTIVE)).thenReturn(3L);

        assertThrows(BadRequestException.class, () -> svc.updateHousehold(adminId, hid,
                UpdateHouseholdRequestDTO.builder().maximumMembers(2).build()));
    }

    @Test
    void memberCannotRemoveMembersOrLeaveAsSoleAdminWithOthers() {
        HouseholdMemberServiceImpl svc = new HouseholdMemberServiceImpl(
                householdRepository, memberRepository, invitationRepository, transferRepository,
                userProfileRepository, discoveryProfileRepository, activityService, balanceService, eventPublisher
        );
        UUID hid = UUID.randomUUID(), memberId = UUID.randomUUID(), targetId = UUID.randomUUID();
        Household h = Household.builder().id(hid).status(HouseholdStatus.ACTIVE).name("Flat").build();
        HouseholdMember nonAdmin = HouseholdMember.builder().household(h).role(HouseholdRole.MEMBER).membershipStatus(MembershipStatus.ACTIVE).build();

        when(householdRepository.findByIdForUpdate(hid)).thenReturn(Optional.of(h));
        when(memberRepository.findByHouseholdIdAndUserIdAndMembershipStatus(hid, memberId, MembershipStatus.ACTIVE))
                .thenReturn(Optional.of(nonAdmin));
        assertThrows(ForbiddenException.class, () -> svc.removeMember(memberId, hid, targetId));

        HouseholdMember admin = HouseholdMember.builder().household(h).role(HouseholdRole.ADMIN).membershipStatus(MembershipStatus.ACTIVE).build();
        when(memberRepository.findByHouseholdIdAndUserIdAndMembershipStatus(hid, memberId, MembershipStatus.ACTIVE))
                .thenReturn(Optional.of(admin));
        when(memberRepository.countByHouseholdIdAndMembershipStatus(hid, MembershipStatus.ACTIVE)).thenReturn(2L);
        assertThrows(BadRequestException.class, () -> svc.leaveHousehold(memberId, hid));
    }
}
