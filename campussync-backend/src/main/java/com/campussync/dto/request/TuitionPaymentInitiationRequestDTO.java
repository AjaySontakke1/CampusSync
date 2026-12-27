package com.campussync.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.math.BigDecimal;

/**
 * Request payload to initiate an online installment payment.
 *
 * The backend always determines the payable installment amount from the database.
 * If an optional amount is supplied by the client, it must match the exact full
 * remaining installment amount; partial or modified amounts are rejected.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TuitionPaymentInitiationRequestDTO {

    @DecimalMin(value = "0.01", message = "Payment amount must be greater than zero")
    private BigDecimal amount;

    @Size(max = 50, message = "Payment method cannot exceed 50 characters")
    private String paymentMethod;
}
