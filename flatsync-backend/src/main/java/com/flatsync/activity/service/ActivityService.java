package com.flatsync.activity.service;

import com.flatsync.activity.enums.ActivityType;
import com.flatsync.activity.responsedtos.ActivityResponseDTO;

import java.util.List;
import java.util.UUID;

public interface ActivityService {

    void recordActivity(UUID userId, ActivityType type, UUID referenceId, String referenceType);

    List<ActivityResponseDTO> getRecentActivities(UUID userId, int limit);
}
