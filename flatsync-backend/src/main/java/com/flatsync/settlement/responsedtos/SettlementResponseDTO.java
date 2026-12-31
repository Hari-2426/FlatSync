package com.flatsync.settlement.responsedtos;

import com.flatsync.settlement.enums.PaymentMethod;
import com.flatsync.settlement.enums.SettlementStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SettlementResponseDTO {
    private UUID id;
    private UUID householdId;
    private UUID senderId;
    private String senderName;
    private String senderAvatarUrl;
    private UUID receiverId;
    private String receiverName;
    private String receiverAvatarUrl;
    private BigDecimal amount;
    private String currency;
    private PaymentMethod paymentMethod;
    private LocalDate paymentDate;
    private String note;
    private SettlementStatus status;
    private boolean incoming;
    private boolean canConfirm;
    private boolean canReject;
    private boolean canCancel;
    private boolean canRequestCorrection;
    private UUID pendingCorrectionId;
    private Instant confirmedAt;
    private Instant rejectedAt;
    private Instant cancelledAt;
    private Instant createdAt;
}
