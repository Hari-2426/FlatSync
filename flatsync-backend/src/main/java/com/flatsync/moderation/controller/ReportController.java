package com.flatsync.moderation.controller;

import com.flatsync.common.responsedtos.ApiResponseDTO;
import com.flatsync.moderation.requestdtos.CreateReportRequestDTO;
import com.flatsync.moderation.responsedtos.ReportResponseDTO;
import com.flatsync.moderation.service.ModerationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/reports")
@RequiredArgsConstructor
@Tag(name = "Reporting", description = "Submit moderation reports securely")
@SecurityRequirement(name = "bearerAuth")
public class ReportController {

    private final ModerationService moderationService;

    @PostMapping
    @Operation(summary = "Submit a moderation report for a flatmate profile")
    public ResponseEntity<ApiResponseDTO<ReportResponseDTO>> submit(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateReportRequestDTO request
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok(ApiResponseDTO.ok("Report submitted", moderationService.submitReport(userId, request)));
    }
}
