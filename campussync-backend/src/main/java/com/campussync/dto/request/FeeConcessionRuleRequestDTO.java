package com.campussync.dto.request;

import com.campussync.enums.ConcessionType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
public class FeeConcessionRuleRequestDTO {

    @NotNull(message = "Admission category is required")
    private Long admissionCategoryId;

    @NotNull(message = "Fee structure is required")
    private Long feeStructureId;

    @NotNull(message = "Concession type is required")
    private ConcessionType concessionType;

    @NotNull(message = "Concession value is required")
    @DecimalMin(value = "0.01", message = "Concession must be greater than zero")
    @Digits(integer = 8, fraction = 2)
    private BigDecimal concessionValue;
}
