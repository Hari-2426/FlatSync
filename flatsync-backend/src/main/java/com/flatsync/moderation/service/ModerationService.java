package com.flatsync.moderation.service;

import com.flatsync.moderation.requestdtos.CreateReportRequestDTO;
import com.flatsync.moderation.responsedtos.BlockedUserResponseDTO;
import com.flatsync.moderation.responsedtos.ReportResponseDTO;

import java.util.List;
import java.util.UUID;

public interface ModerationService {

    void blockProfile(UUID blockerId, UUID targetProfileId);

    void unblockProfile(UUID blockerId, UUID targetProfileId);

    List<BlockedUserResponseDTO> listBlocked(UUID blockerId);

    ReportResponseDTO submitReport(UUID reporterId, CreateReportRequestDTO request);
}
