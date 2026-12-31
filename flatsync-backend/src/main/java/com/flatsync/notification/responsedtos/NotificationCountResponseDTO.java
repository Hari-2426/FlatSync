package com.flatsync.notification.responsedtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationCountResponseDTO {

    private long totalUnread;
    private Map<String, Long> byCategory;
}
