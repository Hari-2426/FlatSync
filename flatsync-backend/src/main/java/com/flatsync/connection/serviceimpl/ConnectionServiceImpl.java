package com.flatsync.connection.serviceimpl;

import com.flatsync.authentication.exception.ConflictException;
import com.flatsync.authentication.exception.TooManyRequestsException;
import com.flatsync.connection.entity.ConnectionRequest;
import com.flatsync.connection.enums.ConnectionStatus;
import com.flatsync.connection.repository.ConnectionRequestRepository;
import com.flatsync.connection.responsedtos.ConnectionActionResponseDTO;
import com.flatsync.connection.responsedtos.ConnectionCountsResponseDTO;
import com.flatsync.connection.responsedtos.ConnectionRequestResponseDTO;
import com.flatsync.connection.service.ConnectionService;
import com.flatsync.exception.BadRequestException;
import com.flatsync.exception.ForbiddenException;
import com.flatsync.exception.ResourceNotFoundException;
import com.flatsync.flatmate.entity.FlatmateDiscoveryProfile;
import com.flatsync.flatmate.enums.DiscoveryVisibility;
import com.flatsync.flatmate.repository.FlatmateDiscoveryProfileRepository;
import com.flatsync.flatmate.responsedtos.FlatmateCardResponseDTO;
import com.flatsync.flatmate.service.FlatmateDiscoveryService;
import com.flatsync.moderation.repository.UserBlockRepository;
import com.flatsync.notification.constants.NotificationConstants;
import com.flatsync.notification.enums.NotificationCategory;
import com.flatsync.notification.enums.NotificationPriority;
import com.flatsync.notification.enums.NotificationType;
import com.flatsync.notification.event.NotificationEvent;
import com.flatsync.user.entity.User;
import com.flatsync.user.enums.AccountStatus;
import com.flatsync.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class ConnectionServiceImpl implements ConnectionService {

    private static final int MAX_REQUESTS_PER_HOUR = 30;
    private static final long HOUR_MILLIS = 3_600_000L;

    private final ConnectionRequestRepository connectionRepository;
    private final FlatmateDiscoveryProfileRepository discoveryProfileRepository;
    private final UserRepository userRepository;
    private final UserBlockRepository userBlockRepository;
    private final FlatmateDiscoveryService discoveryService;
    private final ApplicationEventPublisher eventPublisher;

    private final Map<UUID, Deque<Long>> rateBuckets = new ConcurrentHashMap<>();

    @Override
    @Transactional
    public ConnectionActionResponseDTO sendRequest(UUID senderId, UUID targetProfileId) {
        enforceRateLimit(senderId);

        FlatmateDiscoveryProfile targetFdp = discoveryProfileRepository.findByIdWithUser(targetProfileId)
                .orElseThrow(() -> new ResourceNotFoundException("PROFILE_NOT_FOUND", "Flatmate profile not found."));
        UUID receiverId = targetFdp.getUser().getId();

        if (senderId.equals(receiverId)) {
            throw new BadRequestException("CANNOT_CONNECT_SELF", "You cannot send a connection request to yourself.");
        }

        // Deterministic lock ordering (smaller UUID first) prevents deadlocks under simultaneous opposite requests!
        UUID[] pair = ConnectionRequest.canonicalPair(senderId, receiverId);
        User lowUser = userRepository.findByIdForUpdate(pair[0])
                .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "User account not found."));
        User highUser = userRepository.findByIdForUpdate(pair[1])
                .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "User account not found."));

        User sender = senderId.equals(pair[0]) ? lowUser : highUser;
        User receiver = receiverId.equals(pair[0]) ? lowUser : highUser;

        if (receiver.getAccountStatus() != AccountStatus.ACTIVE || !receiver.isEmailVerified()) {
            throw new ResourceNotFoundException("PROFILE_NOT_FOUND", "This account is not available.");
        }
        if (userBlockRepository.isBlockedEitherDirection(senderId, receiverId)) {
            throw new ForbiddenException("USER_BLOCKED", "You cannot send a request to this user.");
        }
        if (targetFdp.getVisibility() != DiscoveryVisibility.VISIBLE) {
            throw new ResourceNotFoundException("PROFILE_HIDDEN", "This profile is currently hidden from discovery.");
        }

        ConnectionRequest existing = connectionRepository.findActiveForPair(pair[0], pair[1]).orElse(null);
        if (existing != null) {
            if (existing.getStatus() == ConnectionStatus.ACCEPTED) {
                throw new ConflictException("ALREADY_CONNECTED", "You are already connected with this user.");
            }
            if (existing.getSender().getId().equals(senderId)) {
                throw new ConflictException("REQUEST_ALREADY_SENT", "You already have a pending request to this user.");
            }
            throw new ConflictException("INCOMING_REQUEST_EXISTS",
                    "This user already sent you a request. Please accept or decline it in Requests.");
        }

        ConnectionRequest req = ConnectionRequest.builder()
                .sender(sender)
                .receiver(receiver)
                .userLowId(pair[0])
                .userHighId(pair[1])
                .status(ConnectionStatus.PENDING)
                .build();
        req = connectionRepository.saveAndFlush(req);

        eventPublisher.publishEvent(NotificationEvent.builder()
                .recipientId(receiver.getId())
                .actorId(sender.getId())
                .type(NotificationType.CONNECTION_REQUEST_RECEIVED)
                .category(NotificationCategory.CONNECTIONS)
                .priority(NotificationPriority.NORMAL)
                .title("New connection request")
                .message(sender.getFullName() + " sent you a connection request.")
                .referenceType(NotificationConstants.REF_CONNECTION_REQUEST)
                .referenceId(req.getId())
                .deduplicationKey("conn_req:" + req.getId())
                .build());

        return ConnectionActionResponseDTO.builder()
                .requestId(req.getId())
                .status(ConnectionStatus.PENDING)
                .message("Connection request sent.")
                .build();
    }

    @Override
    @Transactional
    public ConnectionActionResponseDTO acceptRequest(UUID actingUserId, UUID requestId) {
        ConnectionRequest req = connectionRepository.findByIdForUpdate(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("REQUEST_NOT_FOUND", "Connection request not found."));

        if (!req.getReceiver().getId().equals(actingUserId)) {
            throw new ForbiddenException("FORBIDDEN", "Only the recipient can accept this request.");
        }
        if (userBlockRepository.isBlockedEitherDirection(req.getSender().getId(), actingUserId)) {
            throw new ForbiddenException("USER_BLOCKED", "Cannot accept request due to block status.");
        }
        if (req.getStatus() == ConnectionStatus.ACCEPTED) {
            return ConnectionActionResponseDTO.builder()
                    .requestId(req.getId())
                    .status(ConnectionStatus.ACCEPTED)
                    .message("Already connected.")
                    .build();
        }
        if (req.getStatus() != ConnectionStatus.PENDING) {
            throw new ConflictException("INVALID_STATE", "This request is no longer pending.");
        }

        req.setStatus(ConnectionStatus.ACCEPTED);
        req.setRespondedAt(Instant.now());
        connectionRepository.saveAndFlush(req);

        eventPublisher.publishEvent(NotificationEvent.builder()
                .recipientId(req.getSender().getId())
                .actorId(actingUserId)
                .type(NotificationType.CONNECTION_REQUEST_ACCEPTED)
                .category(NotificationCategory.CONNECTIONS)
                .priority(NotificationPriority.NORMAL)
                .title("Connection accepted")
                .message(req.getReceiver().getFullName() + " accepted your connection request.")
                .referenceType(NotificationConstants.REF_CONNECTION)
                .referenceId(req.getId())
                .deduplicationKey("conn_acc:" + req.getId())
                .build());

        return ConnectionActionResponseDTO.builder()
                .requestId(req.getId())
                .status(ConnectionStatus.ACCEPTED)
                .message("Connection request accepted.")
                .build();
    }

    @Override
    @Transactional
    public ConnectionActionResponseDTO declineRequest(UUID actingUserId, UUID requestId) {
        ConnectionRequest req = connectionRepository.findByIdForUpdate(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("REQUEST_NOT_FOUND", "Connection request not found."));

        if (!req.getReceiver().getId().equals(actingUserId)) {
            throw new ForbiddenException("FORBIDDEN", "Only the recipient can decline this request.");
        }
        if (req.getStatus() != ConnectionStatus.PENDING) {
            throw new ConflictException("INVALID_STATE", "This request is no longer pending.");
        }

        req.setStatus(ConnectionStatus.DECLINED);
        req.setRespondedAt(Instant.now());
        connectionRepository.saveAndFlush(req);

        return ConnectionActionResponseDTO.builder()
                .requestId(req.getId())
                .status(ConnectionStatus.DECLINED)
                .message("Request declined.")
                .build();
    }

    @Override
    @Transactional
    public ConnectionActionResponseDTO cancelRequest(UUID actingUserId, UUID requestId) {
        ConnectionRequest req = connectionRepository.findByIdForUpdate(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("REQUEST_NOT_FOUND", "Connection request not found."));

        if (!req.getSender().getId().equals(actingUserId)) {
            throw new ForbiddenException("FORBIDDEN", "Only the sender can cancel this request.");
        }
        if (req.getStatus() != ConnectionStatus.PENDING) {
            throw new ConflictException("INVALID_STATE", "This request can no longer be cancelled.");
        }

        req.setStatus(ConnectionStatus.CANCELLED);
        req.setRespondedAt(Instant.now());
        connectionRepository.saveAndFlush(req);

        return ConnectionActionResponseDTO.builder()
                .requestId(req.getId())
                .status(ConnectionStatus.CANCELLED)
                .message("Request cancelled.")
                .build();
    }

    @Override
    @Transactional
    public ConnectionActionResponseDTO removeConnection(UUID actingUserId, UUID connectionId) {
        ConnectionRequest req = connectionRepository.findByIdForUpdate(connectionId)
                .orElseThrow(() -> new ResourceNotFoundException("CONNECTION_NOT_FOUND", "Connection not found."));

        boolean isParticipant = req.getSender().getId().equals(actingUserId)
                || req.getReceiver().getId().equals(actingUserId);
        if (!isParticipant) {
            throw new ForbiddenException("FORBIDDEN", "You are not a participant of this connection.");
        }
        if (req.getStatus() != ConnectionStatus.ACCEPTED) {
            throw new ConflictException("INVALID_STATE", "This connection is no longer active.");
        }

        req.setStatus(ConnectionStatus.REMOVED);
        req.setRespondedAt(Instant.now());
        connectionRepository.saveAndFlush(req);

        return ConnectionActionResponseDTO.builder()
                .requestId(req.getId())
                .status(ConnectionStatus.REMOVED)
                .message("Connection removed.")
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ConnectionRequestResponseDTO> getReceivedRequests(UUID userId, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(0, page), Math.min(48, Math.max(1, size)));
        Page<ConnectionRequest> res = connectionRepository.findReceivedPending(userId, pageable);
        return hydratePage(userId, res, true, null);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ConnectionRequestResponseDTO> getSentRequests(UUID userId, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(0, page), Math.min(48, Math.max(1, size)));
        Page<ConnectionRequest> res = connectionRepository.findSentPending(userId, pageable);
        return hydratePage(userId, res, false, null);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ConnectionRequestResponseDTO> getConnections(UUID userId, String search, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(0, page), Math.min(48, Math.max(1, size)));
        Page<ConnectionRequest> res = connectionRepository.findAcceptedConnections(userId, pageable);
        return hydratePage(userId, res, false, search);
    }

    @Override
    @Transactional(readOnly = true)
    public ConnectionCountsResponseDTO getCounts(UUID userId) {
        return ConnectionCountsResponseDTO.builder()
                .receivedPending(connectionRepository.countReceivedPending(userId))
                .sentPending(connectionRepository.countSentPending(userId))
                .build();
    }

    private Page<ConnectionRequestResponseDTO> hydratePage(
            UUID viewerId,
            Page<ConnectionRequest> pageResult,
            boolean isIncoming,
            String search
    ) {
        List<ConnectionRequest> rows = pageResult.getContent();
        if (rows.isEmpty()) {
            return new PageImpl<>(List.of(), pageResult.getPageable(), pageResult.getTotalElements());
        }

        List<UUID> peerUserIds = rows.stream()
                .map(c -> c.getSender().getId().equals(viewerId) ? c.getReceiver().getId() : c.getSender().getId())
                .toList();

        List<FlatmateCardResponseDTO> cards = discoveryService.hydrateCardsByUserIds(viewerId, peerUserIds, true);
        Map<UUID, FlatmateCardResponseDTO> cardByProfileId = new HashMap<>();
        cards.forEach(c -> cardByProfileId.put(c.getProfileId(), c));

        Map<UUID, FlatmateDiscoveryProfile> fdpByUserId = new HashMap<>();
        discoveryProfileRepository.findAllByUserIdInWithUser(peerUserIds)
                .forEach(f -> fdpByUserId.put(f.getUser().getId(), f));

        List<ConnectionRequestResponseDTO> out = new ArrayList<>();
        for (ConnectionRequest req : rows) {
            User peer = req.getSender().getId().equals(viewerId) ? req.getReceiver() : req.getSender();
            FlatmateDiscoveryProfile fdp = fdpByUserId.get(peer.getId());
            FlatmateCardResponseDTO card = fdp != null ? cardByProfileId.get(fdp.getId()) : null;

            String name = card != null ? card.getDisplayName() : peer.getFullName();
            String city = card != null ? card.getCity() : null;
            String loc = card != null ? card.getPrimaryLocality() : null;

            if (search != null && !search.isBlank()) {
                String q = search.trim().toLowerCase();
                boolean hit = (name != null && name.toLowerCase().contains(q))
                        || (city != null && city.toLowerCase().contains(q))
                        || (loc != null && loc.toLowerCase().contains(q));
                if (!hit) continue;
            }

            out.add(ConnectionRequestResponseDTO.builder()
                    .requestId(req.getId())
                    .profileId(fdp != null ? fdp.getId() : null)
                    .displayName(name)
                    .avatarUrl(card != null ? card.getAvatarUrl() : null)
                    .emailVerified(peer.isEmailVerified())
                    .occupation(card != null ? card.getOccupation() : null)
                    .intent(card != null ? card.getIntent() : null)
                    .city(city)
                    .primaryLocality(loc)
                    .compatibilityScore(card != null ? card.getCompatibilityScore() : null)
                    .comparedFactors(card != null ? card.getComparedFactors() : 0)
                    .status(req.getStatus())
                    .incoming(isIncoming)
                    .profileVisible(fdp != null && fdp.getVisibility() == DiscoveryVisibility.VISIBLE)
                    .createdAt(req.getCreatedAt())
                    .respondedAt(req.getRespondedAt())
                    .build());
        }

        return new PageImpl<>(out, pageResult.getPageable(), pageResult.getTotalElements());
    }

    private void enforceRateLimit(UUID userId) {
        long now = System.currentTimeMillis();
        Deque<Long> q = rateBuckets.computeIfAbsent(userId, k -> new ArrayDeque<>());
        synchronized (q) {
            while (!q.isEmpty() && now - q.peekFirst() > HOUR_MILLIS) {
                q.pollFirst();
            }
            if (q.size() >= MAX_REQUESTS_PER_HOUR) {
                throw new TooManyRequestsException("RATE_LIMITED",
                        "Too many connection requests sent recently. Please try again later.");
            }
            q.addLast(now);
        }
    }
}
