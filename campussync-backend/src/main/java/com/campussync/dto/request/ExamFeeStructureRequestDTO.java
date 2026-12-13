package com.campussync.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.*;

import java.math.BigDecimal;

/**
 * Request payload for creating or updating examination fee rates for an
 * {@link com.campussync.entity.ExaminationSession}.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExamFeeStructureRequestDTO {

    @NotNull(message = "Examination session ID is required")
    @Positive(message = "Examination session ID must be positive")
    private Long examinationSessionId;

    @NotNull(message = "Regular subject fee is required")
    @DecimalMin(value = "0.00", inclusive = true, message = "Regular subject fee cannot be negative")
    @Digits(integer = 8, fraction = 2, message = "Regular subject fee format is invalid")
    private BigDecimal regularSubjectFee;

    @NotNull(message = "Backlog subject fee is required")
    @DecimalMin(value = "0.00", inclusive = true, message = "Backlog subject fee cannot be negative")
    @Digits(integer = 8, fraction = 2, message = "Backlog subject fee format is invalid")
    private BigDecimal backlogSubjectFee;

    // Optional fixed form fee; defaults to 0.00 if omitted.
    @DecimalMin(value = "0.00", inclusive = true, message = "Form fee cannot be negative")
    @Digits(integer = 8, fraction = 2, message = "Form fee format is invalid")
    private BigDecimal formFee;
}
