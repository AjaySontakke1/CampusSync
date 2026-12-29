package com.campussync.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class OfflineFeePaymentRequestDTO {

    @NotBlank(message = "Payment method is required")
    private String paymentMethod;

    @Size(max = 100,
          message = "Transaction ID cannot exceed 100 characters")
    private String transactionId;

    @Size(max = 500,
          message = "Remarks cannot exceed 500 characters")
    private String remarks;
}
