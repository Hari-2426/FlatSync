package com.flatsync.notification.service;

import com.flatsync.notification.entity.NotificationPreference;
import com.flatsync.notification.enums.NotificationCategory;
import com.flatsync.notification.requestdtos.UpdateNotificationPreferenceRequestDTO;
import com.flatsync.notification.responsedtos.NotificationPreferenceResponseDTO;

import java.util.UUID;

public interface NotificationPreferenceService {

    NotificationPreferenceResponseDTO getPreferences(UUID userId);

    NotificationPreferenceResponseDTO updatePreferences(UUID userId, UpdateNotificationPreferenceRequestDTO request);

    NotificationPreference getOrCreateEntity(UUID userId);

    boolean isCategoryEnabled(UUID userId, NotificationCategory category, boolean mandatory);
}
