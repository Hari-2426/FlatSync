package com.flatsync.expense.requestdtos;

import com.flatsync.expense.enums.ExpenseCategory;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExpenseFilterRequestDTO {
    private String search;
    private String month; // YYYY-MM
    private ExpenseCategory category;
    private UUID memberUserId;
    private LocalDate fromDate;
    private LocalDate toDate;
    private Boolean mineOnly;
    private Boolean includeReversed;
    private String cursor;
    private Integer limit;
}
