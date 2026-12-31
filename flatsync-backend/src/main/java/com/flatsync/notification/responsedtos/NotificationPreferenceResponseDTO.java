package com.flatsync.notification.responsedtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationPreferenceResponseDTO {

    private boolean messageNotifications;
    private boolean connectionNotifications;
    private boolean propertyNotifications;
    private boolean enquiryNotifications;
    private boolean householdNotifications;
    private boolean taskNotifications;
    private boolean expenseNotifications;
    private boolean systemNotifications;
    private boolean soundEnabled;
    private boolean mandatorySecurityEnabled;
    private Instant updatedAt;
}
