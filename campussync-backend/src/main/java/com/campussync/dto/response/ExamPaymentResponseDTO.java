package com.campussync.dto.response;

import com.campussync.enums.PaymentStatus;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Response returned when an examination fee payment attempt is initiated or queried.
 */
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

    private BigDecimal amount;

    private String paymentMethod;

    private PaymentStatus status;

    private LocalDateTime initiatedAt;

    private LocalDateTime completedAt;

    private String failureReason;
}
