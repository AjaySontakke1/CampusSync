package com.campussync.dto.response;

import com.campussync.enums.ExaminationFormStatus;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExaminationFormReviewResponseDTO {

    private Long examinationFormId;
    private Long examinationSessionId;
    private String examinationName;
    private Long studentId;
    private String studentName;
    private String rollNumber;
    private LocalDateTime submittedAt;
    private ExaminationFormStatus status;
    private String reviewedBy;
    private LocalDateTime reviewedAt;
    private String reviewRemarks;
}
