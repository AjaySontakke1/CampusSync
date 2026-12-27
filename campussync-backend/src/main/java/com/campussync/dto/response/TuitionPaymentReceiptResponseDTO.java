package com.campussync.dto.response;

import com.campussync.enums.PaymentStatus;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TuitionPaymentReceiptResponseDTO {

    private Long paymentId;

    private String receiptNumber;

    private String studentName;

    private String registrationNumber;

    private String courseName;

    private String semesterName;

    private Integer installmentNumber;

    private BigDecimal amount;

    private String currency;

    private LocalDateTime paymentDate;

    private String paymentMethod;

    private String transactionId;

    private String gatewayTransactionId;

    private PaymentStatus status;
}
