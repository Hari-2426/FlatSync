package com.flatsync.expense.controller;

import com.flatsync.common.responsedtos.ApiResponseDTO;
import com.flatsync.expense.enums.ExpenseCategory;
import com.flatsync.expense.requestdtos.CreateExpenseRequestDTO;
import com.flatsync.expense.requestdtos.ExpenseFilterRequestDTO;
import com.flatsync.expense.requestdtos.ExpensePreviewRequestDTO;
import com.flatsync.expense.requestdtos.UpdateExpenseRequestDTO;
import com.flatsync.expense.responsedtos.ExpenseDetailsResponseDTO;
import com.flatsync.expense.responsedtos.ExpensePreviewResponseDTO;
import com.flatsync.expense.responsedtos.ExpenseResponseDTO;
import com.flatsync.expense.responsedtos.ExpenseSummaryResponseDTO;
import com.flatsync.expense.service.ExpenseService;
import com.flatsync.expense.service.ExpenseSplitService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/expenses")
@RequiredArgsConstructor
@Tag(name = "Expenses", description = "Shared household expenses, splits, payer confirmation, and audited reversals.")
public class ExpenseController {

    private final ExpenseService expenseService;
    private final ExpenseSplitService splitService;

    @PostMapping("/preview")
    @Operation(summary = "Preview live exact paise split allocation without saving")
    public ResponseEntity<ApiResponseDTO<ExpensePreviewResponseDTO>> preview(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody ExpensePreviewRequestDTO request
    ) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Preview calculated",
                splitService.preview(UUID.fromString(jwt.getSubject()),
                        request.getTotalAmount(), request.getSplitType(), request.getParticipants())));
    }

    @PostMapping
    @Operation(summary = "Create a shared household expense")
    public ResponseEntity<ApiResponseDTO<ExpenseResponseDTO>> create(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateExpenseRequestDTO request
    ) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Expense saved",
                expenseService.createExpense(UUID.fromString(jwt.getSubject()), request)));
    }

    @GetMapping
    @Operation(summary = "List household expenses with filters and cursor pagination")
    public ResponseEntity<ApiResponseDTO<ExpenseSummaryResponseDTO>> list(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String month,
            @RequestParam(required = false) ExpenseCategory category,
            @RequestParam(required = false) UUID memberUserId,
            @RequestParam(required = false) LocalDate fromDate,
            @RequestParam(required = false) LocalDate toDate,
            @RequestParam(required = false) Boolean mineOnly,
            @RequestParam(required = false) Boolean includeReversed,
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = "25") int limit
    ) {
        ExpenseFilterRequestDTO filter = ExpenseFilterRequestDTO.builder()
                .search(search)
                .month(month)
                .category(category)
                .memberUserId(memberUserId)
                .fromDate(fromDate)
                .toDate(toDate)
                .mineOnly(mineOnly)
                .includeReversed(includeReversed)
                .cursor(cursor)
                .limit(limit)
                .build();
        return ResponseEntity.ok(ApiResponseDTO.ok("Expenses loaded",
                expenseService.listExpenses(UUID.fromString(jwt.getSubject()), filter)));
    }

    @GetMapping("/{expenseId}")
    @Operation(summary = "Get expense details and revision audit trail")
    public ResponseEntity<ApiResponseDTO<ExpenseDetailsResponseDTO>> details(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID expenseId
    ) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Expense details loaded",
                expenseService.getExpenseDetails(UUID.fromString(jwt.getSubject()), expenseId)));
    }

    @PutMapping("/{expenseId}")
    @Operation(summary = "Update an expense (creator only; reverses previous ledger posting)")
    public ResponseEntity<ApiResponseDTO<ExpenseResponseDTO>> update(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID expenseId,
            @Valid @RequestBody UpdateExpenseRequestDTO request
    ) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Expense updated",
                expenseService.updateExpense(UUID.fromString(jwt.getSubject()), expenseId, request)));
    }

    @DeleteMapping("/{expenseId}")
    @Operation(summary = "Reverse/delete an expense via audited compensating ledger entry")
    public ResponseEntity<ApiResponseDTO<Void>> delete(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID expenseId,
            @RequestParam(required = false) String reason
    ) {
        expenseService.reverseExpense(UUID.fromString(jwt.getSubject()), expenseId, reason);
        return ResponseEntity.ok(ApiResponseDTO.ok("Expense reversed"));
    }

    @PostMapping("/{expenseId}/confirm-payer")
    @Operation(summary = "Confirm expense recorded with you as payer and post to ledger")
    public ResponseEntity<ApiResponseDTO<ExpenseResponseDTO>> confirmPayer(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID expenseId
    ) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Expense confirmed",
                expenseService.confirmPayer(UUID.fromString(jwt.getSubject()), expenseId)));
    }

    @PostMapping("/{expenseId}/reject-payer")
    @Operation(summary = "Decline expense recorded with you as payer")
    public ResponseEntity<ApiResponseDTO<ExpenseResponseDTO>> rejectPayer(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID expenseId,
            @RequestParam(required = false) String reason
    ) {
        return ResponseEntity.ok(ApiResponseDTO.ok("Expense rejected",
                expenseService.rejectPayer(UUID.fromString(jwt.getSubject()), expenseId, reason)));
    }
}
