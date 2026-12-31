package com.flatsync.notification.responsedtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationPageResponseDTO {

    private List<NotificationResponseDTO> items;
    private String nextCursor;
    private boolean hasMore;
    private long unreadCount;
}
