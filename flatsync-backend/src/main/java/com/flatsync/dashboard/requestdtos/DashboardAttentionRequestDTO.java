package com.flatsync.dashboard.requestdtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DashboardAttentionRequestDTO {
    private Integer page;
    private Integer size;
    private String category;
    private boolean expand;
}
