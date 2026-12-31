package com.flatsync.notification.requestdtos;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateNotificationPreferenceRequestDTO {

    @NotNull(message = "messageNotifications is required")
    private Boolean messageNotifications;

    @NotNull(message = "connectionNotifications is required")
    private Boolean connectionNotifications;

    @NotNull(message = "propertyNotifications is required")
    private Boolean propertyNotifications;

    @NotNull(message = "enquiryNotifications is required")
    private Boolean enquiryNotifications;

    private Boolean householdNotifications;

    private Boolean taskNotifications;

    private Boolean expenseNotifications;

    @NotNull(message = "systemNotifications is required")
    private Boolean systemNotifications;

    @NotNull(message = "soundEnabled is required")
    private Boolean soundEnabled;
}
