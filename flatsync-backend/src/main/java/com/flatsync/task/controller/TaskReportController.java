package com.flatsync.task.controller;

import com.flatsync.common.responsedtos.ApiResponseDTO;
import com.flatsync.task.responsedtos.TaskReportResponseDTO;
import com.flatsync.task.service.TaskReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/tasks/reports")
@RequiredArgsConstructor
@Tag(name = "Task Insights", description = "Household task contribution statistics and distributions.")
public class TaskReportController {

    private final TaskReportService reportService;

    @GetMapping("/summary")
    @Operation(summary = "Get full task insights summary report")
    public ResponseEntity<ApiResponseDTO<TaskReportResponseDTO>> getSummary(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "THIS_MONTH") String period
    ) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Task report loaded",
                reportService.getSummaryReport(UUID.fromString(jwt.getSubject()), period)));
    }

    @GetMapping("/members")
    @Operation(summary = "Get member-wise contribution statistics")
    public ResponseEntity<ApiResponseDTO<List<TaskReportResponseDTO.MemberContributionDTO>>> getMembers(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "THIS_MONTH") String period
    ) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Member contributions loaded",
                reportService.getMemberContributions(UUID.fromString(jwt.getSubject()), period)));
    }

    @GetMapping("/categories")
    @Operation(summary = "Get category-wise task distribution")
    public ResponseEntity<ApiResponseDTO<List<TaskReportResponseDTO.CategoryDistributionDTO>>> getCategories(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "THIS_MONTH") String period
    ) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Category distribution loaded",
                reportService.getCategoryDistribution(UUID.fromString(jwt.getSubject()), period)));
    }
}
