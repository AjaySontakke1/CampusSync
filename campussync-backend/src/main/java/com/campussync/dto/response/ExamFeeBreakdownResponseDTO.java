package com.campussync.dto.response;

import com.campussync.enums.ExamFeeStatus;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Itemized examination fee breakdown for a student's {@link com.campussync.entity.ExaminationForm}.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExamFeeBreakdownResponseDTO {

    private Long examFeeId;

    private Long examinationFormId;

    private Long examinationSessionId;

    private String examinationName;

    private int regularSubjectCount;

    private BigDecimal regularSubjectRate;

    private BigDecimal regularAmount;

    private int backlogSubjectCount;

    private BigDecimal backlogSubjectRate;

    private BigDecimal backlogAmount;

    private BigDecimal formFee;

    private BigDecimal lateFee;

    private BigDecimal totalAmount;

    private ExamFeeStatus status;

    private LocalDateTime paidAt;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
