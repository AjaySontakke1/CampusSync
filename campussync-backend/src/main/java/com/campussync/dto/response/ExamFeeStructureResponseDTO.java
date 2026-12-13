package com.campussync.dto.response;

import com.campussync.enums.ExamSessionStatus;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Response payload exposing configured examination fee rates for a session.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExamFeeStructureResponseDTO {

    private Long examFeeStructureId;

    private Long examinationSessionId;

    private String examinationName;

    private ExamSessionStatus sessionStatus;

    private BigDecimal regularSubjectFee;

    private BigDecimal backlogSubjectFee;

    private BigDecimal formFee;

    private boolean active;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
