package com.flatsync.settlement.requestdtos;

import com.flatsync.settlement.enums.PaymentMethod;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateSettlementRequestDTO {

    @NotNull(message = "receiverUserId is required")
    private UUID receiverUserId;

    @NotNull(message = "Amount is required")
    private BigDecimal amount;

    @NotNull(message = "Payment method is required")
    private PaymentMethod paymentMethod;

    private LocalDate paymentDate;

    @Size(max = 500)
    private String note;

    @Size(max = 120)
    private String idempotencyKey;
}
