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
public class TuitionPaymentResponseDTO {

    private Long paymentId;

    private Long feeId;

    private Long installmentId;

    private Integer installmentNumber;

    private String transactionReference;

    private String receiptNumber;

    private String gatewayName;

    private String gatewayOrderId;

    private String gatewayTransactionId;

    private BigDecimal amount;

    private String originalCurrency;

    private BigDecimal exchangeRate;

    private BigDecimal gatewayAmount;

    private String gatewayCurrency;

    private String approvalUrl;

    private String paymentMethod;

    private PaymentStatus status;

    private boolean reusedExistingOrder;

    private String message;

    private LocalDateTime paymentDate;

    private LocalDateTime completedAt;

    private String failureReason;
}
