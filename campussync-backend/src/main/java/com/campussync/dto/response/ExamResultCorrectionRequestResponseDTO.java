package com.campussync.dto.response;

import com.campussync.enums.ResultCorrectionRequestStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExamResultCorrectionRequestResponseDTO {

    private Long requestId;
    private String requestNumber;
    private Long examResultId;
    private Long studentId;
    private String studentName;
    private String rollNumber;
    private String examTitle;
    private String subjectName;
    private String description;
    private String physicalApplicationNumber;
    private LocalDate receivedDate;
    private ResultCorrectionRequestStatus status;
    private String registeredBy;
    private LocalDateTime createdAt;
    private String reviewRemarks;
    private String reviewedBy;
    private LocalDateTime reviewedAt;
}
