package com.flatsync.connection.service;

import com.flatsync.connection.responsedtos.ConnectionActionResponseDTO;
import com.flatsync.connection.responsedtos.ConnectionCountsResponseDTO;
import com.flatsync.connection.responsedtos.ConnectionRequestResponseDTO;
import org.springframework.data.domain.Page;

import java.util.UUID;

public interface ConnectionService {

    ConnectionActionResponseDTO sendRequest(UUID senderId, UUID targetProfileId);

    ConnectionActionResponseDTO acceptRequest(UUID actingUserId, UUID requestId);

    ConnectionActionResponseDTO declineRequest(UUID actingUserId, UUID requestId);

    ConnectionActionResponseDTO cancelRequest(UUID actingUserId, UUID requestId);

    ConnectionActionResponseDTO removeConnection(UUID actingUserId, UUID connectionId);

    Page<ConnectionRequestResponseDTO> getReceivedRequests(UUID userId, int page, int size);

    Page<ConnectionRequestResponseDTO> getSentRequests(UUID userId, int page, int size);

    Page<ConnectionRequestResponseDTO> getConnections(UUID userId, String search, int page, int size);

    ConnectionCountsResponseDTO getCounts(UUID userId);
}
