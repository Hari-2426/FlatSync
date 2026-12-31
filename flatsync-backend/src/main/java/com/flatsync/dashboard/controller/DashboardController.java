package com.flatsync.dashboard.controller;

import com.flatsync.common.responsedtos.ApiResponseDTO;
import com.flatsync.dashboard.responsedtos.AttentionSummaryResponseDTO;
import com.flatsync.dashboard.responsedtos.DailySummaryResponseDTO;
import com.flatsync.dashboard.responsedtos.DashboardResponseDTO;
import com.flatsync.dashboard.responsedtos.FinancialOverviewResponseDTO;
import com.flatsync.dashboard.responsedtos.WeeklyPlannerResponseDTO;
import com.flatsync.dashboard.service.DashboardAttentionService;
import com.flatsync.dashboard.service.DashboardFinancialService;
import com.flatsync.dashboard.service.DashboardPlannerService;
import com.flatsync.dashboard.service.DashboardService;
import com.flatsync.dashboard.validator.DashboardValidator;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/dashboard")
@RequiredArgsConstructor
@Tag(name = "Dashboard", description = "Personalised daily overview aggregating tasks, finances, household actions, and requests")
@SecurityRequirement(name = "bearerAuth")
public class DashboardController {

    private final DashboardService dashboardService;
    private final DashboardAttentionService attentionService;
    private final DashboardFinancialService financialService;
    private final DashboardPlannerService plannerService;
    private final DashboardValidator validator;

    @GetMapping
    @Operation(summary = "Retrieve initial personalised dashboard data for the authenticated user")
    public ResponseEntity<ApiResponseDTO<DashboardResponseDTO>> getDashboard(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) Integer months,
            @RequestParam(required = false) String scope,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate weekStart,
            @RequestParam(required = false) String timezone,
            @RequestHeader(value = "X-Timezone", required = false) String tzHeader
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        String tz = timezone != null && !timezone.isBlank() ? timezone : tzHeader;
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore().cachePrivate())
                .body(ApiResponseDTO.ok(
                        "Dashboard fetched",
                        dashboardService.getDashboard(userId, months, scope, weekStart, tz)
                ));
    }

    @GetMapping("/summary")
    @Operation(summary = "Retrieve personalised daily greeting and summary text")
    public ResponseEntity<ApiResponseDTO<DailySummaryResponseDTO>> getSummary(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) String timezone,
            @RequestHeader(value = "X-Timezone", required = false) String tzHeader
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        String tz = timezone != null && !timezone.isBlank() ? timezone : tzHeader;
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore().cachePrivate())
                .body(ApiResponseDTO.ok(
                        "Dashboard summary fetched",
                        dashboardService.getDailySummary(userId, tz)
                ));
    }

    @GetMapping("/attention")
    @Operation(summary = "Retrieve prioritised actionable items needing the user's attention")
    public ResponseEntity<ApiResponseDTO<AttentionSummaryResponseDTO>> getAttention(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String category,
            @RequestParam(defaultValue = "false") boolean expand
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        int safePage = validator.normalizePage(page);
        int safeSize = validator.normalizePageSize(size, expand);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore().cachePrivate())
                .body(ApiResponseDTO.ok(
                        "Attention items fetched",
                        attentionService.getAttentionSummary(userId, safePage, safeSize, category)
                ));
    }

    @GetMapping("/financial")
    @Operation(summary = "Retrieve household financial overview and monthly spending trend")
    public ResponseEntity<ApiResponseDTO<FinancialOverviewResponseDTO>> getFinancial(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) Integer months,
            @RequestParam(required = false) String scope
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        int safeMonths = validator.validateMonths(months);
        String safeScope = validator.validateScope(scope);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore().cachePrivate())
                .body(ApiResponseDTO.ok(
                        "Financial overview fetched",
                        financialService.getFinancialOverview(userId, safeMonths, safeScope)
                ));
    }

    @GetMapping("/planner")
    @Operation(summary = "Retrieve seven-day Monday-to-Sunday weekly task planner")
    public ResponseEntity<ApiResponseDTO<WeeklyPlannerResponseDTO>> getPlanner(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate weekStart
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore().cachePrivate())
                .body(ApiResponseDTO.ok(
                        "Weekly planner fetched",
                        plannerService.getWeeklyPlanner(userId, weekStart)
                ));
    }
}
