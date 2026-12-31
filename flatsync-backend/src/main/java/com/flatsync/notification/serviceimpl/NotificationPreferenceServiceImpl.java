package com.flatsync.notification.serviceimpl;

import com.flatsync.exception.ResourceNotFoundException;
import com.flatsync.notification.entity.NotificationPreference;
import com.flatsync.notification.enums.NotificationCategory;
import com.flatsync.notification.mapper.NotificationMapper;
import com.flatsync.notification.repository.NotificationPreferenceRepository;
import com.flatsync.notification.requestdtos.UpdateNotificationPreferenceRequestDTO;
import com.flatsync.notification.responsedtos.NotificationPreferenceResponseDTO;
import com.flatsync.notification.service.NotificationPreferenceService;
import com.flatsync.user.entity.User;
import com.flatsync.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class NotificationPreferenceServiceImpl implements NotificationPreferenceService {

    private final NotificationPreferenceRepository preferenceRepository;
    private final UserRepository userRepository;
    private final NotificationMapper mapper;

    @Override
    @Transactional
    public NotificationPreferenceResponseDTO getPreferences(UUID userId) {
        return mapper.toPreferenceDTO(getOrCreateEntity(userId));
    }

    @Override
    @Transactional
    public NotificationPreferenceResponseDTO updatePreferences(
            UUID userId, UpdateNotificationPreferenceRequestDTO request) {
        NotificationPreference pref = getOrCreateEntity(userId);
        pref.setMessageNotifications(Boolean.TRUE.equals(request.getMessageNotifications()));
        pref.setConnectionNotifications(Boolean.TRUE.equals(request.getConnectionNotifications()));
        pref.setPropertyNotifications(Boolean.TRUE.equals(request.getPropertyNotifications()));
        pref.setEnquiryNotifications(Boolean.TRUE.equals(request.getEnquiryNotifications()));
        if (request.getHouseholdNotifications() != null) {
            pref.setHouseholdNotifications(request.getHouseholdNotifications());
        }
        if (request.getTaskNotifications() != null) {
            pref.setTaskNotifications(request.getTaskNotifications());
        }
        if (request.getExpenseNotifications() != null) {
            pref.setExpenseNotifications(request.getExpenseNotifications());
        }
        pref.setSystemNotifications(Boolean.TRUE.equals(request.getSystemNotifications()));
        pref.setSoundEnabled(Boolean.TRUE.equals(request.getSoundEnabled()));
        pref = preferenceRepository.saveAndFlush(pref);
        return mapper.toPreferenceDTO(pref);
    }

    @Override
    @Transactional
    public NotificationPreference getOrCreateEntity(UUID userId) {
        return preferenceRepository.findByUserId(userId).orElseGet(() -> {
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "User not found."));
            try {
                return preferenceRepository.saveAndFlush(NotificationPreference.builder()
                        .user(user)
                        .messageNotifications(true)
                        .connectionNotifications(true)
                        .propertyNotifications(true)
                        .enquiryNotifications(true)
                        .householdNotifications(true)
                        .taskNotifications(true)
                        .expenseNotifications(true)
                        .systemNotifications(true)
                        .soundEnabled(false)
                        .build());
            } catch (DataIntegrityViolationException concurrentCreate) {
                return preferenceRepository.findByUserId(userId)
                        .orElseThrow(() -> concurrentCreate);
            }
        });
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isCategoryEnabled(UUID userId, NotificationCategory category, boolean mandatory) {
        if (mandatory) {
            return true;
        }
        NotificationPreference pref = preferenceRepository.findByUserId(userId).orElse(null);
        if (pref == null) {
            // Safe defaults for users who have not customized preferences yet
            return true;
        }
        return switch (category) {
            case MESSAGES -> pref.isMessageNotifications();
            case CONNECTIONS -> pref.isConnectionNotifications();
            case PROPERTIES -> pref.isPropertyNotifications();
            case ENQUIRIES -> pref.isEnquiryNotifications();
            case HOUSEHOLD -> pref.isHouseholdNotifications();
            case TASKS -> pref.isTaskNotifications();
            case EXPENSES -> pref.isExpenseNotifications();
            case SYSTEM -> pref.isSystemNotifications();
        };
    }
}
