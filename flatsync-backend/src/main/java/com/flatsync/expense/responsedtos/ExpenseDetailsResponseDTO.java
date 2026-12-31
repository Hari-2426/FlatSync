package com.flatsync.expense.responsedtos;

import com.flatsync.expense.enums.ExpenseRevisionAction;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExpenseDetailsResponseDTO {
    private ExpenseResponseDTO expense;
    private List<RevisionDTO> revisions;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RevisionDTO {
        private UUID id;
        private int revisionNumber;
        private ExpenseRevisionAction actionType;
        private String changedByName;
        private String reason;
        private Map<String, Object> previousSnapshot;
        private Map<String, Object> updatedSnapshot;
        private Instant createdAt;
    }
}
