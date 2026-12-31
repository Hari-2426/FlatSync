package com.flatsync.taskswap.service;

import com.flatsync.taskswap.requestdtos.CreateTaskSwapRequestDTO;
import com.flatsync.taskswap.responsedtos.TaskSwapResponseDTO;

import java.util.List;
import java.util.UUID;

public interface TaskSwapService {
    TaskSwapResponseDTO createSwap(UUID userId, CreateTaskSwapRequestDTO request);
    List<TaskSwapResponseDTO> listSwaps(UUID userId);
    TaskSwapResponseDTO acceptSwap(UUID userId, UUID swapId);
    TaskSwapResponseDTO rejectSwap(UUID userId, UUID swapId);
    TaskSwapResponseDTO cancelSwap(UUID userId, UUID swapId);
    int expireStaleSwaps();
}
