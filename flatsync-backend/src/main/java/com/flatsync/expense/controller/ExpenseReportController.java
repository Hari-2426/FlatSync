package com.flatsync.expense.controller;

import com.flatsync.common.responsedtos.ApiResponseDTO;
import com.flatsync.expense.responsedtos.ExpenseReportResponseDTO;
import com.flatsync.expense.service.ExpenseReportService;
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
@RequestMapping("/api/v1/expenses/reports")
@RequiredArgsConstructor
@Tag(name = "Expense Insights", description = "Personal and household spending analytics.")
public class ExpenseReportController {

    private final ExpenseReportService reportService;

    @GetMapping("/summary")
    @Operation(summary = "Get spending insights summary, categories, and monthly trends")
    public ResponseEntity<ApiResponseDTO<ExpenseReportResponseDTO>> summary(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "PERSONAL") String scope,
            @RequestParam(defaultValue = "6") int months
    ) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Expense insights loaded",
                reportService.getSummary(UUID.fromString(jwt.getSubject()), scope, months)));
    }

    @GetMapping("/categories")
    @Operation(summary = "Get category-wise spending distribution")
    public ResponseEntity<ApiResponseDTO<List<ExpenseReportResponseDTO.CategorySliceDTO>>> categories(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "PERSONAL") String scope,
            @RequestParam(defaultValue = "6") int months
    ) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Category breakdown loaded",
                reportService.getCategories(UUID.fromString(jwt.getSubject()), scope, months)));
    }

    @GetMapping("/monthly")
    @Operation(summary = "Get monthly spending trend")
    public ResponseEntity<ApiResponseDTO<List<ExpenseReportResponseDTO.MonthlyPointDTO>>> monthly(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "PERSONAL") String scope,
            @RequestParam(defaultValue = "6") int months
    ) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Monthly trend loaded",
                reportService.getMonthly(UUID.fromString(jwt.getSubject()), scope, months)));
    }
}
