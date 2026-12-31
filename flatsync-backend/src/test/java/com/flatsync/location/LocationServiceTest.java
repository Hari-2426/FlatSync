package com.flatsync.location;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flatsync.discovery.repository.PropertyDiscoveryRepository;
import com.flatsync.exception.BadRequestException;
import com.flatsync.location.entity.City;
import com.flatsync.location.entity.UserSearchLocation;
import com.flatsync.location.enums.LocationMode;
import com.flatsync.location.enums.LocationType;
import com.flatsync.location.repository.LocationRepository;
import com.flatsync.location.repository.UserSearchLocationRepository;
import com.flatsync.location.requestdtos.ReverseGeocodeRequestDTO;
import com.flatsync.location.requestdtos.UpdateSearchLocationRequestDTO;
import com.flatsync.location.responsedtos.LocationSuggestionResponseDTO;
import com.flatsync.location.responsedtos.SearchLocationResponseDTO;
import com.flatsync.location.serviceimpl.GeocodingServiceImpl;
import com.flatsync.location.serviceimpl.LocationServiceImpl;
import com.flatsync.user.entity.User;
import com.flatsync.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LocationServiceTest {

    @Mock
    private LocationRepository locationRepository;
    @Mock
    private UserSearchLocationRepository userSearchLocationRepository;
    @Mock
    private PropertyDiscoveryRepository discoveryRepository;
    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private LocationServiceImpl locationService;

    private City bengaluru;
    private City kurnool;
    private User user;
    private UUID userId;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        user = User.builder().email("qa@flatsync.local").build();
        ReflectionTestUtils.setField(user, "id", userId);

        bengaluru = City.builder()
                .canonicalName("Bengaluru")
                .stateName("Karnataka")
                .aliases("bangalore|blr")
                .popular(true)
                .displayOrder(1)
                .build();
        ReflectionTestUtils.setField(bengaluru, "id", UUID.randomUUID());

        kurnool = City.builder()
                .canonicalName("Kurnool")
                .stateName("Andhra Pradesh")
                .aliases("kurnool")
                .popular(false)
                .displayOrder(60)
                .build();
        ReflectionTestUtils.setField(kurnool, "id", UUID.randomUUID());
    }

    @Test
    void resolveExactCity_normalizesBangaloreAliasToBengaluru() {
        when(locationRepository.findExactCandidates(eq("bengaluru"), anyString()))
                .thenReturn(List.of(bengaluru));

        Optional<City> resolved = locationService.resolveExactCity("  Bangalore  ");

        assertThat(resolved).isPresent();
        assertThat(resolved.get().getCanonicalName()).isEqualTo("Bengaluru");
        assertThat(resolved.get().getStateName()).isEqualTo("Karnataka");
    }

    @Test
    void searchLocations_returnsKurnoolEvenWithZeroActiveListings() {
        when(locationRepository.searchCities("kurnool", "kurnool%", "%kurnool%"))
                .thenReturn(List.of(kurnool));
        when(discoveryRepository.findMatchingActiveLocations("%kurnool%"))
                .thenReturn(List.of());
        when(discoveryRepository.findMatchingActiveTitles("%kurnool%"))
                .thenReturn(List.of());

        List<LocationSuggestionResponseDTO> results = locationService.searchLocations("Kurnool", true, 10);

        assertThat(results).hasSize(1);
        assertThat(results.get(0).getType()).isEqualTo(LocationType.CITY);
        assertThat(results.get(0).getCity()).isEqualTo("Kurnool");
        assertThat(results.get(0).getState()).isEqualTo("Andhra Pradesh");
    }

    @Test
    void updateSelectedLocation_persistsAllCitiesWithoutRequiringCity() {
        when(userRepository.findByIdForUpdate(userId)).thenReturn(Optional.of(user));
        when(userSearchLocationRepository.saveAndFlush(any(UserSearchLocation.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        UpdateSearchLocationRequestDTO req = UpdateSearchLocationRequestDTO.builder()
                .locationMode(LocationMode.ALL_CITIES)
                .locationSource("MANUAL")
                .build();

        SearchLocationResponseDTO res = locationService.updateSelectedLocation(userId, req);

        assertThat(res.getLocationMode()).isEqualTo(LocationMode.ALL_CITIES);
        assertThat(res.getCity()).isNull();
        verify(userSearchLocationRepository).clearCurrentSelection(userId);
    }

    @Test
    void updateSelectedLocation_requiresCityWhenModeIsCity() {
        when(userRepository.findByIdForUpdate(userId)).thenReturn(Optional.of(user));

        UpdateSearchLocationRequestDTO req = UpdateSearchLocationRequestDTO.builder()
                .locationMode(LocationMode.CITY)
                .city("   ")
                .build();

        assertThatThrownBy(() -> locationService.updateSelectedLocation(userId, req))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("City name is required");
        verify(userSearchLocationRepository, never()).saveAndFlush(any());
    }

    @Test
    void updateSelectedLocation_deduplicatesAndCapsRecentHistoryAtFive() {
        when(userRepository.findByIdForUpdate(userId)).thenReturn(Optional.of(user));
        when(locationRepository.findExactCandidates(eq("kurnool"), anyString()))
                .thenReturn(List.of(kurnool));
        when(userSearchLocationRepository.saveAndFlush(any(UserSearchLocation.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        List<UserSearchLocation> sixRows = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            sixRows.add(UserSearchLocation.builder()
                    .user(user)
                    .cityName("City" + i)
                    .locationMode(LocationMode.CITY)
                    .selectedAt(Instant.now().minusSeconds(i * 10L))
                    .build());
        }
        when(userSearchLocationRepository.findRecentByUserId(userId)).thenReturn(sixRows);

        UpdateSearchLocationRequestDTO req = UpdateSearchLocationRequestDTO.builder()
                .locationMode(LocationMode.CITY)
                .city("Kurnool")
                .locationSource("MANUAL")
                .build();

        SearchLocationResponseDTO res = locationService.updateSelectedLocation(userId, req);

        assertThat(res.getCity()).isEqualTo("Kurnool");
        assertThat(res.getState()).isEqualTo("Andhra Pradesh");
        verify(userSearchLocationRepository).deleteDuplicateRecentNoLocality(userId, "Kurnool");

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<UserSearchLocation>> captor = ArgumentCaptor.forClass(List.class);
        verify(userSearchLocationRepository).deleteAll(captor.capture());
        assertThat(captor.getValue()).hasSize(1);
        assertThat(captor.getValue().get(0).getCityName()).isEqualTo("City5");
    }

    @Test
    void geocodingService_failsGracefullyWhenProviderDisabled() {
        GeocodingServiceImpl geo = new GeocodingServiceImpl(locationService, new ObjectMapper());
        ReflectionTestUtils.setField(geo, "provider", "disabled");
        lenient().when(locationRepository.findExactCandidates(anyString(), anyString())).thenReturn(List.of());

        ReverseGeocodeRequestDTO req = ReverseGeocodeRequestDTO.builder()
                .latitude(15.8281)
                .longitude(78.0373)
                .build();

        assertThatThrownBy(() -> geo.reverseGeocode(req))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("not configured");
    }
}
