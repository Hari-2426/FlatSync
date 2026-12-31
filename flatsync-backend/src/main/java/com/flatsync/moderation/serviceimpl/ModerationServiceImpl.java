package com.flatsync.moderation.serviceimpl;

import com.flatsync.authentication.exception.TooManyRequestsException;
import com.flatsync.connection.entity.ConnectionRequest;
import com.flatsync.connection.enums.ConnectionStatus;
import com.flatsync.connection.repository.ConnectionRequestRepository;
import com.flatsync.exception.BadRequestException;
import com.flatsync.exception.ResourceNotFoundException;
import com.flatsync.flatmate.entity.FlatmateDiscoveryProfile;
import com.flatsync.flatmate.repository.FlatmateDiscoveryProfileRepository;
import com.flatsync.moderation.entity.UserBlock;
import com.flatsync.moderation.entity.UserReport;
import com.flatsync.moderation.enums.ReportStatus;
import com.flatsync.moderation.repository.UserBlockRepository;
import com.flatsync.moderation.repository.UserReportRepository;
import com.flatsync.moderation.requestdtos.CreateReportRequestDTO;
import com.flatsync.moderation.responsedtos.BlockedUserResponseDTO;
import com.flatsync.moderation.responsedtos.ReportResponseDTO;
import com.flatsync.moderation.service.ModerationService;
import com.flatsync.savedflatmate.repository.SavedFlatmateRepository;
import com.flatsync.user.entity.User;
import com.flatsync.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ModerationServiceImpl implements ModerationService {

    private static final int MAX_REPORTS_PER_HOUR = 10;

    private final UserBlockRepository blockRepository;
    private final UserReportRepository reportRepository;
    private final FlatmateDiscoveryProfileRepository discoveryProfileRepository;
    private final ConnectionRequestRepository connectionRepository;
    private final SavedFlatmateRepository savedFlatmateRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional
    public void blockProfile(UUID blockerId, UUID targetProfileId) {
        FlatmateDiscoveryProfile target = discoveryProfileRepository.findByIdWithUser(targetProfileId)
                .orElseThrow(() -> new ResourceNotFoundException("PROFILE_NOT_FOUND", "Profile not found."));
        UUID targetUserId = target.getUser().getId();

        if (blockerId.equals(targetUserId)) {
            throw new BadRequestException("CANNOT_BLOCK_SELF", "You cannot block yourself.");
        }

        // Deterministic lock order matching ConnectionServiceImpl so block vs. connect serialize safely!
        UUID[] pair = ConnectionRequest.canonicalPair(blockerId, targetUserId);
        userRepository.findByIdForUpdate(pair[0]);
        userRepository.findByIdForUpdate(pair[1]);

        blockRepository.insertIgnore(UUID.randomUUID(), blockerId, targetUserId);
        connectionRepository.terminateActivePair(pair[0], pair[1], ConnectionStatus.REMOVED);
        savedFlatmateRepository.deleteBothDirections(blockerId, targetUserId);
    }

    @Override
    @Transactional
    public void unblockProfile(UUID blockerId, UUID targetProfileId) {
        FlatmateDiscoveryProfile target = discoveryProfileRepository.findByIdWithUser(targetProfileId).orElse(null);
        if (target != null) {
            // Unblocking NEVER restores previous connections or saved relationships
            blockRepository.deleteByBlockerAndBlocked(blockerId, target.getUser().getId());
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<BlockedUserResponseDTO> listBlocked(UUID blockerId) {
        List<UserBlock> blocks = blockRepository.findAllByBlockerIdWithUser(blockerId);
        if (blocks.isEmpty()) return List.of();

        List<UUID> blockedUserIds = blocks.stream().map(b -> b.getBlockedUser().getId()).toList();
        Map<UUID, UUID> profileIdByUserId = new HashMap<>();
        discoveryProfileRepository.findAllByUserIdInWithUser(blockedUserIds)
                .forEach(f -> profileIdByUserId.put(f.getUser().getId(), f.getId()));

        return blocks.stream().map(b -> BlockedUserResponseDTO.builder()
                .blockId(b.getId())
                .profileId(profileIdByUserId.get(b.getBlockedUser().getId()))
                .displayName(b.getBlockedUser().getFullName())
                .blockedAt(b.getCreatedAt())
                .build()).toList();
    }

    @Override
    @Transactional
    public ReportResponseDTO submitReport(UUID reporterId, CreateReportRequestDTO request) {
        FlatmateDiscoveryProfile target = discoveryProfileRepository.findByIdWithUser(request.getReportedProfileId())
                .orElseThrow(() -> new ResourceNotFoundException("PROFILE_NOT_FOUND", "Profile not found."));
        UUID targetUserId = target.getUser().getId();

        if (reporterId.equals(targetUserId)) {
            throw new BadRequestException("CANNOT_REPORT_SELF", "You cannot report your own profile.");
        }

        Instant oneHourAgo = Instant.now().minus(1, ChronoUnit.HOURS);
        if (reportRepository.countRecentByReporter(reporterId, oneHourAgo) >= MAX_REPORTS_PER_HOUR) {
            throw new TooManyRequestsException("RATE_LIMITED", "Too many reports submitted recently. Please wait before submitting another.");
        }

        Instant oneDayAgo = Instant.now().minus(24, ChronoUnit.HOURS);
        if (reportRepository.existsByReporterIdAndReportedUserIdAndCreatedAtAfter(reporterId, targetUserId, oneDayAgo)) {
            throw new BadRequestException("DUPLICATE_REPORT", "You have already reported this profile recently. Our team will review it.");
        }

        User reporter = userRepository.getReferenceById(reporterId);
        UserReport saved = reportRepository.saveAndFlush(UserReport.builder()
                .reporter(reporter)
                .reportedUser(target.getUser())
                .reason(request.getReason())
                .description(request.getDescription() != null ? request.getDescription().trim() : null)
                .status(ReportStatus.PENDING)
                .build());

        return ReportResponseDTO.builder()
                .reportId(saved.getId())
                .status(saved.getStatus())
                .submittedAt(saved.getCreatedAt())
                .build();
    }
}
