package com.flatsync.location.service;

import com.flatsync.location.requestdtos.ReverseGeocodeRequestDTO;
import com.flatsync.location.responsedtos.LocationResponseDTO;

public interface GeocodingService {
    LocationResponseDTO reverseGeocode(ReverseGeocodeRequestDTO request);
}
