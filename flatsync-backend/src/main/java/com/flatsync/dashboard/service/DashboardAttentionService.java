package com.flatsync.dashboard.service;

import com.flatsync.dashboard.responsedtos.AttentionItemResponseDTO;
import com.flatsync.dashboard.responsedtos.AttentionSummaryResponseDTO;

import java.util.List;
import java.util.UUID;

public interface DashboardAttentionService {
    List<AttentionItemResponseDTO> collectAllItems(UUID userId);
    AttentionSummaryResponseDTO getAttentionSummary(UUID userId, int page, int size, String category);
}
