package com.campussync.dto.response;

import com.campussync.enums.ResultStatus;
import com.campussync.enums.ResultWorkflowStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExamMarksEntryResponseDTO {

    private Long resultId;

    private Long examId;
    private String examTitle;
    private String subjectName;
    private String subjectCode;

    private Long studentId;
    private String rollNumber;
    private String studentName;

    private Integer marksObtained;
    private Integer maxMarks;
    private String grade;

    private ResultStatus status;
    private ResultWorkflowStatus workflowStatus;

    private String remarks;
    private String rejectionReason;
    private LocalDateTime submittedAt;
}
