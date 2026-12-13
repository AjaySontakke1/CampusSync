package com.campussync.dto.response;

import com.campussync.enums.PaymentStatus;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Historical summary of an examination fee payment attempt.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExamPaymentHistoryResponseDTO {

    private Long examPaymentId;

    private String transactionReference;

    private String gatewayName;

    private String gatewayOrderId;

    private String gatewayTransactionId;

    private BigDecimal amount;

    private String paymentMethod;

    private PaymentStatus status;

    private LocalDateTime initiatedAt;

    private LocalDateTime completedAt;

    private String failureReason;
}
