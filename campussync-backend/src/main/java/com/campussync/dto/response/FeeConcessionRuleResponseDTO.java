package com.campussync.dto.response;

import com.campussync.enums.ConcessionType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FeeConcessionRuleResponseDTO {

    private Long ruleId;

    private Long admissionCategoryId;
    private String categoryCode;
    private String categoryName;

    private Long feeStructureId;
    private BigDecimal originalFeeAmount;

    private ConcessionType concessionType;
    private BigDecimal concessionValue;

    private boolean active;
    private LocalDateTime createdAt;
}
