package com.flatsync.location.serviceimpl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flatsync.exception.BadRequestException;
import com.flatsync.location.entity.City;
import com.flatsync.location.requestdtos.ReverseGeocodeRequestDTO;
import com.flatsync.location.responsedtos.LocationResponseDTO;
import com.flatsync.location.service.GeocodingService;
import com.flatsync.location.service.LocationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Optional;

/**
 * Reverse-geocoding service resolving browser coordinates to a city/state ONLY.
 * Coordinates are NEVER logged or persisted.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GeocodingServiceImpl implements GeocodingService {

    private final LocationService locationService;
    private final ObjectMapper objectMapper;

    @Value("${app.geocoding.provider:nominatim}")
    private String provider;

    @Value("${app.geocoding.base-url:https://nominatim.openstreetmap.org/reverse}")
    private String baseUrl;

    @Value("${app.geocoding.user-agent:FlatSync/1.0}")
    private String userAgent;

    @Value("${app.geocoding.timeout-ms:5000}")
    private int timeoutMs;

    @Override
    public LocationResponseDTO reverseGeocode(ReverseGeocodeRequestDTO request) {
        if (!"nominatim".equalsIgnoreCase(provider)) {
            throw new BadRequestException("GEOCODING_UNAVAILABLE",
                    "Automatic location detection is not configured right now. Please search for a city instead.");
        }

        try {
            String url = String.format("%s?format=jsonv2&zoom=10&addressdetails=1&lat=%s&lon=%s",
                    baseUrl, request.getLatitude(), request.getLongitude());

            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofMillis(timeoutMs))
                    .build();

            HttpRequest httpReq = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofMillis(timeoutMs))
                    .header("User-Agent", userAgent)
                    .header("Accept", "application/json")
                    .GET()
                    .build();

            HttpResponse<String> response = client.send(httpReq, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 429) {
                throw new BadRequestException("GEOCODING_RATE_LIMIT",
                        "Location lookup is temporarily busy. Please search for a city instead.");
            }
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new BadRequestException("GEOCODING_FAILED",
                        "Unable to determine your city right now. Please search manually.");
            }

            JsonNode root = objectMapper.readTree(response.body());
            JsonNode address = root.path("address");

            String detectedCity = firstNonBlank(
                    address.path("city").asText(null),
                    address.path("town").asText(null),
                    address.path("municipality").asText(null),
                    address.path("city_district").asText(null),
                    address.path("county").asText(null),
                    address.path("state_district").asText(null)
            );
            String detectedState = firstNonBlank(address.path("state").asText(null));

            if (detectedCity == null) {
                throw new BadRequestException("LOCATION_UNRESOLVED",
                        "Could not identify a city from your current position. Please search manually.");
            }

            Optional<City> canonical = locationService.resolveExactCity(detectedCity);
            if (canonical.isPresent()) {
                City c = canonical.get();
                return LocationResponseDTO.builder()
                        .id(c.getId())
                        .city(c.getCanonicalName())
                        .state(c.getStateName())
                        .unionTerritory(c.isUnionTerritory())
                        .popular(c.isPopular())
                        .build();
            }

            return LocationResponseDTO.builder()
                    .city(detectedCity)
                    .state(detectedState)
                    .unionTerritory(false)
                    .popular(false)
                    .build();
        } catch (BadRequestException ex) {
            throw ex;
        } catch (Exception ex) {
            // Never log coordinates
            log.warn("Reverse geocoding request failed: {}", ex.getClass().getSimpleName());
            throw new BadRequestException("GEOCODING_FAILED",
                    "Unable to detect your city right now. Please search for a city instead.");
        }
    }

    private String firstNonBlank(String... values) {
        if (values == null) return null;
        for (String v : values) {
            if (v != null && !v.isBlank()) {
                return v.trim();
            }
        }
        return null;
    }
}
