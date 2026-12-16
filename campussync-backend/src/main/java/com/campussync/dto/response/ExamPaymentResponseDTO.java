package com.campussync.dto.response;

import com.campussync.enums.PaymentStatus;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExamPaymentResponseDTO {

    private Long examPaymentId;

    private Long examFeeId;

    private Long examinationFormId;

    private String transactionReference;

    private String gatewayName;

    private String gatewayOrderId;

    private String gatewayTransactionId;

    // Original examination fee
    private BigDecimal amount;

    private String originalCurrency;

    // PayPal conversion snapshot
    private BigDecimal exchangeRate;

    private BigDecimal gatewayAmount;

    private String gatewayCurrency;

    // PayPal approval URL
    private String approvalUrl;

    private String paymentMethod;

    private PaymentStatus status;

    private LocalDateTime initiatedAt;

    private LocalDateTime completedAt;

    private String failureReason;
}
