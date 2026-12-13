package com.campussync.dto.request;

import jakarta.validation.constraints.Size;
import lombok.*;

/**
 * Request payload to initiate an examination fee payment attempt.
 * Intentionally omits any amount field so the backend derives the payable total from {@link com.campussync.entity.ExamFee}.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExamPaymentInitiationRequestDTO {

    @Size(max = 50, message = "Payment method cannot exceed 50 characters")
    private String paymentMethod;
}
