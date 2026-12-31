package com.flatsync.notification.requestdtos;

import com.flatsync.notification.enums.NotificationCategory;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationFilterRequestDTO {

    private NotificationCategory category;
    private Boolean unreadOnly;
    private String cursor;
    private Integer limit;
}
