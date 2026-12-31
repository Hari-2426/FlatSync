package com.flatsync.dashboard;

import com.flatsync.activity.entity.UserActivity;
import com.flatsync.activity.enums.ActivityType;
import com.flatsync.activity.repository.UserActivityRepository;
import com.flatsync.activity.responsedtos.ActivityResponseDTO;
import com.flatsync.activity.serviceimpl.ActivityServiceImpl;
import com.flatsync.listing.entity.FlatListing;
import com.flatsync.listing.enums.ListingStatus;
import com.flatsync.listing.mapper.ListingMapper;
import com.flatsync.listing.repository.ListingRepository;
import com.flatsync.listing.repository.ListingRevisionImageRepository;
import com.flatsync.listing.repository.ListingRevisionRepository;
import com.flatsync.recentlyviewed.repository.RecentlyViewedListingRepository;
import com.flatsync.recentlyviewed.serviceimpl.RecentlyViewedListingServiceImpl;
import com.flatsync.savedlisting.repository.SavedListingRepository;
import com.flatsync.user.entity.User;
import com.flatsync.user.enums.AccountStatus;
import com.flatsync.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DashboardAndRecentViewsTest {

    @Mock private RecentlyViewedListingRepository recentRepository;
    @Mock private ListingRepository listingRepository;
    @Mock private ListingRevisionRepository revisionRepository;
    @Mock private ListingRevisionImageRepository revisionImageRepository;
    @Mock private SavedListingRepository savedListingRepository;
    @Mock private UserRepository userRepository;
    @Mock private ListingMapper listingMapper;
    @Mock private UserActivityRepository activityRepository;

    @Test
    void recordView_skipsOwnersOwnListingAndDraftListings() {
        RecentlyViewedListingServiceImpl service = new RecentlyViewedListingServiceImpl(
                recentRepository, listingRepository, revisionRepository, revisionImageRepository,
                savedListingRepository, userRepository, listingMapper
        );
        UUID ownerId = UUID.randomUUID();
        UUID listingId = UUID.randomUUID();

        User owner = User.builder().accountStatus(AccountStatus.ACTIVE).build();
        ReflectionTestUtils.setField(owner, "id", ownerId);

        FlatListing ownListing = FlatListing.builder()
                .owner(owner)
                .status(ListingStatus.ACTIVE)
                .publishedRevisionId(UUID.randomUUID())
                .build();
        ReflectionTestUtils.setField(ownListing, "id", listingId);

        when(listingRepository.findById(listingId)).thenReturn(Optional.of(ownListing));

        service.recordView(ownerId, listingId);

        verify(recentRepository, never()).upsertView(any(), any(), any());

        UUID otherUser = UUID.randomUUID();
        ownListing.setStatus(ListingStatus.DRAFT);
        service.recordView(otherUser, listingId);

        verify(recentRepository, never()).upsertView(any(), any(), any());
    }

    @Test
    void recordView_upsertsAndPrunesToTwentyForEligibleNonOwnedActiveListing() {
        RecentlyViewedListingServiceImpl service = new RecentlyViewedListingServiceImpl(
                recentRepository, listingRepository, revisionRepository, revisionImageRepository,
                savedListingRepository, userRepository, listingMapper
        );
        UUID viewerId = UUID.randomUUID();
        UUID ownerId = UUID.randomUUID();
        UUID listingId = UUID.randomUUID();

        User owner = User.builder().accountStatus(AccountStatus.ACTIVE).build();
        ReflectionTestUtils.setField(owner, "id", ownerId);
        FlatListing active = FlatListing.builder()
                .owner(owner)
                .status(ListingStatus.ACTIVE)
                .publishedRevisionId(UUID.randomUUID())
                .build();
        ReflectionTestUtils.setField(active, "id", listingId);

        when(listingRepository.findById(listingId)).thenReturn(Optional.of(active));

        service.recordView(viewerId, listingId);

        verify(userRepository).findByIdForUpdate(viewerId);
        verify(recentRepository).upsertView(any(UUID.class), eq(viewerId), eq(listingId));
        verify(recentRepository).pruneOverflow(viewerId, 20);
    }

    @Test
    void recordActivity_deduplicatesWithinFiveSecondWindow() {
        ActivityServiceImpl service = new ActivityServiceImpl(
                activityRepository, userRepository, listingRepository, revisionRepository
        );
        UUID userId = UUID.randomUUID();
        UUID listingId = UUID.randomUUID();

        when(activityRepository.existsByUserIdAndActivityTypeAndReferenceIdAndCreatedAtAfter(
                eq(userId), eq(ActivityType.LISTING_PUBLISHED), eq(listingId), any(Instant.class)))
                .thenReturn(true);

        service.recordActivity(userId, ActivityType.LISTING_PUBLISHED, listingId, "LISTING");

        verify(activityRepository, never()).save(any(UserActivity.class));
    }

    @Test
    void getRecentActivities_handlesRemovedListingGracefully() {
        ActivityServiceImpl service = new ActivityServiceImpl(
                activityRepository, userRepository, listingRepository, revisionRepository
        );
        UUID userId = UUID.randomUUID();
        UUID removedId = UUID.randomUUID();

        UserActivity ev = UserActivity.builder()
                .id(UUID.randomUUID())
                .activityType(ActivityType.LISTING_PUBLISHED)
                .referenceId(removedId)
                .referenceType("LISTING")
                .createdAt(Instant.now())
                .build();
        FlatListing removed = FlatListing.builder().status(ListingStatus.REMOVED).build();
        ReflectionTestUtils.setField(removed, "id", removedId);

        when(activityRepository.findByUserIdOrderByCreatedAtDesc(eq(userId), any()))
                .thenReturn(new PageImpl<>(List.of(ev)));
        when(listingRepository.findAllById(List.of(removedId))).thenReturn(List.of(removed));

        List<ActivityResponseDTO> out = service.getRecentActivities(userId, 5);

        assertThat(out).hasSize(1);
        assertThat(out.get(0).isResourceAccessible()).isFalse();
        assertThat(out.get(0).getTargetPath()).isNull();
        assertThat(out.get(0).getMessage()).isEqualTo("Your listing was published.");
    }
}
