package com.campussync.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExamResultCorrectionHistoryResponseDTO {

    private Long historyId;

    private Long examResultId;

    private Long correctionRequestId;

    private Integer oldMarks;

    private Integer newMarks;

    private Integer maxMarks;

    private String oldGrade;

    private String newGrade;

    private String oldStatus;

    private String newStatus;

    private String correctionReason;

    private String correctedBy;

    private LocalDateTime correctedAt;
}
