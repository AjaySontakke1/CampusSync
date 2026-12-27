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
public class TuitionPaymentDetailsResponseDTO {

    private Long paymentId;

    private Long feeId;

    private Long installmentId;

    private Integer installmentNumber;

    private BigDecimal amount;

    private String currency;

    private String transactionId;

    private String paymentMethod;

    private String gatewayName;

    private LocalDateTime paymentDate;

    private LocalDateTime completedAt;

    private PaymentStatus status;
}
