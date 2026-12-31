package com.flatsync.flatmate;

import com.flatsync.authentication.exception.ConflictException;
import com.flatsync.connection.entity.ConnectionRequest;
import com.flatsync.connection.enums.ConnectionStatus;
import com.flatsync.connection.repository.ConnectionRequestRepository;
import com.flatsync.connection.serviceimpl.ConnectionServiceImpl;
import com.flatsync.exception.BadRequestException;
import com.flatsync.exception.ForbiddenException;
import com.flatsync.exception.ResourceNotFoundException;
import com.flatsync.flatmate.entity.FlatmateDiscoveryProfile;
import com.flatsync.flatmate.enums.CompatibilityStatus;
import com.flatsync.flatmate.enums.DiscoveryVisibility;
import com.flatsync.flatmate.enums.FlatmateIntent;
import com.flatsync.flatmate.mapper.FlatmateMapper;
import com.flatsync.flatmate.repository.FlatmateDiscoveryProfileRepository;
import com.flatsync.flatmate.requestdtos.UpdateVisibilityRequestDTO;
import com.flatsync.flatmate.responsedtos.CompatibilityResponseDTO;
import com.flatsync.flatmate.service.CompatibilityService;
import com.flatsync.flatmate.service.FlatmateDiscoveryService;
import com.flatsync.flatmate.serviceimpl.CompatibilityServiceImpl;
import com.flatsync.flatmate.serviceimpl.FlatmateProfileServiceImpl;
import com.flatsync.flatmate.validator.FlatmateValidator;
import com.flatsync.listing.repository.ListingRepository;
import com.flatsync.listing.repository.ListingRevisionImageRepository;
import com.flatsync.listing.repository.ListingRevisionRepository;
import com.flatsync.location.service.LocationService;
import com.flatsync.moderation.repository.UserBlockRepository;
import com.flatsync.moderation.repository.UserReportRepository;
import com.flatsync.moderation.serviceimpl.ModerationServiceImpl;
import com.flatsync.preference.entity.DiscoveryPreference;
import com.flatsync.preference.enums.CleanlinessLevel;
import com.flatsync.preference.enums.DrinkingHabit;
import com.flatsync.preference.enums.FoodPreference;
import com.flatsync.preference.enums.PetPreference;
import com.flatsync.preference.enums.SleepSchedule;
import com.flatsync.preference.enums.SmokingHabit;
import com.flatsync.preference.repository.DiscoveryPreferenceRepository;
import com.flatsync.preference.repository.LifestylePreferenceRepository;
import com.flatsync.profile.entity.UserProfile;
import com.flatsync.profile.repository.UserProfileRepository;
import com.flatsync.savedflatmate.repository.SavedFlatmateRepository;
import com.flatsync.user.entity.User;
import com.flatsync.user.enums.AccountStatus;
import com.flatsync.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FlatmateAndConnectionTest {

    private final CompatibilityService compatibilityService = new CompatibilityServiceImpl();

    @Mock private ConnectionRequestRepository connectionRepository;
    @Mock private FlatmateDiscoveryProfileRepository discoveryProfileRepository;
    @Mock private UserRepository userRepository;
    @Mock private UserBlockRepository userBlockRepository;
    @Mock private UserReportRepository userReportRepository;
    @Mock private SavedFlatmateRepository savedFlatmateRepository;
    @Mock private FlatmateDiscoveryService discoveryService;

    @Test
    void compatibility_calculatesExactNormalizedWeightedScore() {
        CompatibilityService.ComparableSnapshot viewer = new CompatibilityService.ComparableSnapshot(
                FlatmateIntent.NEEDS_ROOM, "Hyderabad", List.of("Madhapur"),
                new BigDecimal("12000"), new BigDecimal("18000"), null,
                LocalDate.now().plusDays(10), false, false,
                FoodPreference.VEGETARIAN, SmokingHabit.NO, DrinkingHabit.NO,
                CleanlinessLevel.VERY_CLEAN, SleepSchedule.EARLY_BIRD, PetPreference.PET_FRIENDLY
        );
        CompatibilityService.ComparableSnapshot candidate = new CompatibilityService.ComparableSnapshot(
                FlatmateIntent.HAS_FLAT, "Hyderabad", List.of("Madhapur"),
                null, null, new BigDecimal("15000"),
                null, false, true,
                FoodPreference.VEGETARIAN, SmokingHabit.NO, DrinkingHabit.NO,
                CleanlinessLevel.VERY_CLEAN, SleepSchedule.EARLY_BIRD, PetPreference.PET_FRIENDLY
        );

        CompatibilityResponseDTO res = compatibilityService.calculate(viewer, candidate);

        assertThat(res.isSufficientData()).isTrue();
        assertThat(res.getScore()).isEqualTo(100);
        assertThat(res.getComparedFactors()).isEqualTo(9);
        assertThat(res.getEarnedWeight()).isEqualTo(100);
        assertThat(res.getApplicableWeight()).isEqualTo(100);
    }

    @Test
    void compatibility_excludesMissingFactorsAndReturnsNullWhenFewerThanThree() {
        CompatibilityService.ComparableSnapshot sparseA = new CompatibilityService.ComparableSnapshot(
                FlatmateIntent.NEEDS_ROOM, "Bengaluru", List.of(),
                null, null, null, null, false, false,
                FoodPreference.VEGETARIAN, null, null, null, null, null
        );
        CompatibilityService.ComparableSnapshot sparseB = new CompatibilityService.ComparableSnapshot(
                FlatmateIntent.SEARCH_TOGETHER, "Bengaluru", List.of(),
                null, null, null, null, false, false,
                FoodPreference.VEGETARIAN, null, null, null, null, null
        );

        CompatibilityResponseDTO res = compatibilityService.calculate(sparseA, sparseB);

        assertThat(res.isSufficientData()).isFalse();
        assertThat(res.getComparedFactors()).isEqualTo(2);
        assertThat(res.getScore()).isNull();
    }

    @Test
    void compatibility_handlesPartialLocalityAndDifferentSleepSchedule() {
        CompatibilityService.ComparableSnapshot viewer = new CompatibilityService.ComparableSnapshot(
                FlatmateIntent.NEEDS_ROOM, "Hyderabad", List.of("Madhapur"),
                new BigDecimal("10000"), new BigDecimal("16000"), null,
                null, true, false,
                FoodPreference.VEGETARIAN, SmokingHabit.NO, DrinkingHabit.OCCASIONALLY,
                CleanlinessLevel.MODERATE, SleepSchedule.EARLY_BIRD, null
        );
        CompatibilityService.ComparableSnapshot candidate = new CompatibilityService.ComparableSnapshot(
                FlatmateIntent.HAS_FLAT, "Hyderabad", List.of("Gachibowli"),
                null, null, new BigDecimal("15000"),
                null, false, true,
                FoodPreference.VEGETARIAN, SmokingHabit.NO, DrinkingHabit.NO,
                CleanlinessLevel.MODERATE, SleepSchedule.NIGHT_OWL, null
        );

        CompatibilityResponseDTO res = compatibilityService.calculate(viewer, candidate);

        assertThat(res.isSufficientData()).isTrue();
        assertThat(res.getComparedFactors()).isEqualTo(8);
        assertThat(res.getApplicableWeight()).isEqualTo(95); // pets excluded
        assertThat(res.getFactors().stream()
                .filter(f -> f.getFactor().equals("location")).findFirst().orElseThrow().getStatus())
                .isEqualTo(CompatibilityStatus.PARTIAL);
        assertThat(res.getFactors().stream()
                .filter(f -> f.getFactor().equals("sleep")).findFirst().orElseThrow().getStatus())
                .isEqualTo(CompatibilityStatus.DIFFERS);
    }

    @Test
    void connectionService_preventsSelfHiddenBlockedAndOppositeDuplicate() {
        ConnectionServiceImpl svc = new ConnectionServiceImpl(
                connectionRepository, discoveryProfileRepository, userRepository,
                userBlockRepository, discoveryService,
                org.mockito.Mockito.mock(org.springframework.context.ApplicationEventPublisher.class)
        );
        UUID aId = UUID.fromString("00000000-0000-0000-0000-000000000001");
        UUID bId = UUID.fromString("00000000-0000-0000-0000-000000000002");
        UUID bProfileId = UUID.randomUUID();

        User a = User.builder().accountStatus(AccountStatus.ACTIVE).emailVerified(true).build();
        ReflectionTestUtils.setField(a, "id", aId);
        User b = User.builder().accountStatus(AccountStatus.ACTIVE).emailVerified(true).build();
        ReflectionTestUtils.setField(b, "id", bId);

        FlatmateDiscoveryProfile bFdp = FlatmateDiscoveryProfile.builder()
                .user(b).intent(FlatmateIntent.HAS_FLAT).visibility(DiscoveryVisibility.HIDDEN).build();
        ReflectionTestUtils.setField(bFdp, "id", bProfileId);

        when(discoveryProfileRepository.findByIdWithUser(bProfileId)).thenReturn(Optional.of(bFdp));

        // Self connect rejected
        assertThatThrownBy(() -> svc.sendRequest(bId, bProfileId))
                .isInstanceOf(BadRequestException.class);

        when(userRepository.findByIdForUpdate(aId)).thenReturn(Optional.of(a));
        when(userRepository.findByIdForUpdate(bId)).thenReturn(Optional.of(b));

        // Hidden profile rejected
        assertThatThrownBy(() -> svc.sendRequest(aId, bProfileId))
                .isInstanceOf(ResourceNotFoundException.class);

        // Blocked rejected
        bFdp.setVisibility(DiscoveryVisibility.VISIBLE);
        when(userBlockRepository.isBlockedEitherDirection(aId, bId)).thenReturn(true);
        assertThatThrownBy(() -> svc.sendRequest(aId, bProfileId))
                .isInstanceOf(ForbiddenException.class);

        // Opposite-direction incoming request returns ConflictException instead of duplicate
        when(userBlockRepository.isBlockedEitherDirection(aId, bId)).thenReturn(false);
        ConnectionRequest incoming = ConnectionRequest.builder()
                .id(UUID.randomUUID()).sender(b).receiver(a).userLowId(aId).userHighId(bId)
                .status(ConnectionStatus.PENDING).build();
        when(connectionRepository.findActiveForPair(aId, bId)).thenReturn(Optional.of(incoming));

        assertThatThrownBy(() -> svc.sendRequest(aId, bProfileId))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already sent you a request");
    }

    @Test
    void connectionService_enforcesReceiverOnlyAcceptAndSenderOnlyCancel() {
        ConnectionServiceImpl svc = new ConnectionServiceImpl(
                connectionRepository, discoveryProfileRepository, userRepository,
                userBlockRepository, discoveryService,
                org.mockito.Mockito.mock(org.springframework.context.ApplicationEventPublisher.class)
        );
        UUID senderId = UUID.randomUUID();
        UUID receiverId = UUID.randomUUID();
        UUID outsiderId = UUID.randomUUID();
        UUID reqId = UUID.randomUUID();

        User sender = User.builder().accountStatus(AccountStatus.ACTIVE).build();
        ReflectionTestUtils.setField(sender, "id", senderId);
        User receiver = User.builder().accountStatus(AccountStatus.ACTIVE).build();
        ReflectionTestUtils.setField(receiver, "id", receiverId);

        ConnectionRequest pending = ConnectionRequest.builder()
                .id(reqId).sender(sender).receiver(receiver).status(ConnectionStatus.PENDING).build();
        when(connectionRepository.findByIdForUpdate(reqId)).thenReturn(Optional.of(pending));

        assertThatThrownBy(() -> svc.acceptRequest(senderId, reqId)).isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> svc.acceptRequest(outsiderId, reqId)).isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> svc.cancelRequest(receiverId, reqId)).isInstanceOf(ForbiddenException.class);

        var accepted = svc.acceptRequest(receiverId, reqId);
        assertThat(accepted.getStatus()).isEqualTo(ConnectionStatus.ACCEPTED);
    }

    @Test
    void moderationService_blockTerminatesConnectionsAndDeletesSaves() {
        ModerationServiceImpl svc = new ModerationServiceImpl(
                userBlockRepository, userReportRepository, discoveryProfileRepository,
                connectionRepository, savedFlatmateRepository, userRepository
        );
        UUID aId = UUID.fromString("00000000-0000-0000-0000-000000000001");
        UUID bId = UUID.fromString("00000000-0000-0000-0000-000000000002");
        UUID bProfileId = UUID.randomUUID();

        User b = User.builder().build();
        ReflectionTestUtils.setField(b, "id", bId);
        FlatmateDiscoveryProfile bFdp = FlatmateDiscoveryProfile.builder().user(b).build();
        ReflectionTestUtils.setField(bFdp, "id", bProfileId);

        when(discoveryProfileRepository.findByIdWithUser(bProfileId)).thenReturn(Optional.of(bFdp));

        svc.blockProfile(aId, bProfileId);

        verify(userRepository).findByIdForUpdate(aId);
        verify(userRepository).findByIdForUpdate(bId);
        verify(userBlockRepository).insertIgnore(any(UUID.class), eq(aId), eq(bId));
        verify(connectionRepository).terminateActivePair(aId, bId, ConnectionStatus.REMOVED);
        verify(savedFlatmateRepository).deleteBothDirections(aId, bId);
    }

    @Test
    void profileService_rejectsVisibleWithoutPreferredCityAndServesSafePreview() {
        UserProfileRepository upRepo = org.mockito.Mockito.mock(UserProfileRepository.class);
        DiscoveryPreferenceRepository dpRepo = org.mockito.Mockito.mock(DiscoveryPreferenceRepository.class);
        LifestylePreferenceRepository lpRepo = org.mockito.Mockito.mock(LifestylePreferenceRepository.class);
        ListingRepository listingRepo = org.mockito.Mockito.mock(ListingRepository.class);
        ListingRevisionRepository revRepo = org.mockito.Mockito.mock(ListingRevisionRepository.class);
        ListingRevisionImageRepository imgRepo = org.mockito.Mockito.mock(ListingRevisionImageRepository.class);
        LocationService locSvc = org.mockito.Mockito.mock(LocationService.class);

        FlatmateProfileServiceImpl svc = new FlatmateProfileServiceImpl(
                discoveryProfileRepository, userRepository, upRepo, dpRepo, lpRepo,
                listingRepo, revRepo, imgRepo, locSvc, new FlatmateMapper(), new FlatmateValidator()
        );

        UUID uid = UUID.randomUUID();
        User u = User.builder().fullName("Asha Rao").email("asha@example.com").emailVerified(true).accountStatus(AccountStatus.ACTIVE).build();
        ReflectionTestUtils.setField(u, "id", uid);

        when(userRepository.findById(uid)).thenReturn(Optional.of(u));
        when(userRepository.findByIdForUpdate(uid)).thenReturn(Optional.of(u));
        when(discoveryProfileRepository.findByUserIdWithUser(uid)).thenReturn(Optional.empty());
        when(upRepo.findByUserId(uid)).thenReturn(Optional.of(UserProfile.builder().user(u).bio("Clean & calm").build()));
        when(dpRepo.findByUserIdWithLocalities(uid)).thenReturn(Optional.empty());
        when(lpRepo.findByUserId(uid)).thenReturn(Optional.empty());

        // Unconfigured user gets safe HIDDEN preview without throwing
        var preview = svc.getMyPreview(uid);
        assertThat(preview.isConfigured()).isFalse();
        assertThat(preview.getVisibility()).isEqualTo(DiscoveryVisibility.HIDDEN);
        assertThat(preview.getDisplayName()).isEqualTo("Asha Rao");

        // Enabling VISIBLE without preferred city throws clean BadRequestException
        assertThatThrownBy(() -> svc.updateVisibility(uid, new UpdateVisibilityRequestDTO(DiscoveryVisibility.VISIBLE)))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("preferred city");

        // Adding preferred city allows idempotent creation + VISIBLE transition
        DiscoveryPreference dp = DiscoveryPreference.builder().preferredCity("Bengaluru").build();
        when(dpRepo.findByUserIdWithLocalities(uid)).thenReturn(Optional.of(dp));
        when(listingRepo.findAllByOwnerIdAndStatusNot(eq(uid), any())).thenReturn(List.of());
        when(discoveryProfileRepository.saveAndFlush(any(FlatmateDiscoveryProfile.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        var updated = svc.updateVisibility(uid, new UpdateVisibilityRequestDTO(DiscoveryVisibility.VISIBLE));
        assertThat(updated.getVisibility()).isEqualTo(DiscoveryVisibility.VISIBLE);
        assertThat(updated.getEffectiveCity()).isEqualTo("Bengaluru");

        // Regression test: unsigned UUID ordering matches PostgreSQL chk_conn_canonical_order
        UUID lowUnsigned = UUID.fromString("254ab695-c556-4fc5-91f6-02680a57fc13");
        UUID highUnsigned = UUID.fromString("cc56ab63-f715-4558-a971-6b05451c28ce");
        UUID[] pair = ConnectionRequest.canonicalPair(highUnsigned, lowUnsigned);
        assertThat(pair[0]).isEqualTo(lowUnsigned);
        assertThat(pair[1]).isEqualTo(highUnsigned);
    }
}
