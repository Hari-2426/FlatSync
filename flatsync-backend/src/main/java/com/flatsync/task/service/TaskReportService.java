package com.flatsync.task.service;

import com.flatsync.task.responsedtos.TaskReportResponseDTO;

import java.util.List;
import java.util.UUID;

public interface TaskReportService {
    TaskReportResponseDTO getSummaryReport(UUID userId, String period);
    List<TaskReportResponseDTO.MemberContributionDTO> getMemberContributions(UUID userId, String period);
    List<TaskReportResponseDTO.CategoryDistributionDTO> getCategoryDistribution(UUID userId, String period);
}
