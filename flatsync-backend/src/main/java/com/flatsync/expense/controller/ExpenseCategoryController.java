package com.flatsync.expense.controller;

import com.flatsync.common.responsedtos.ApiResponseDTO;
import com.flatsync.expense.enums.ExpenseCategory;
import com.flatsync.expense.responsedtos.ExpenseCategoryResponseDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/api/v1/expenses")
@Tag(name = "Expense Categories", description = "Predefined shared expense categories.")
public class ExpenseCategoryController {

    @GetMapping("/categories")
    @Operation(summary = "Get predefined expense categories")
    public ResponseEntity<ApiResponseDTO<List<ExpenseCategoryResponseDTO>>> getCategories() {
        List<ExpenseCategoryResponseDTO> list = Arrays.stream(ExpenseCategory.values())
                .map(c -> ExpenseCategoryResponseDTO.builder()
                        .code(c.name())
                        .label(c.getLabel())
                        .icon(c.getIcon())
                        .build())
                .toList();
        return ResponseEntity.ok(ApiResponseDTO.ok("Expense categories loaded", list));
    }
}
