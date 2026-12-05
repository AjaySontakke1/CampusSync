package com.campussync.dto.response;

import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentAssignmentSubmissionResponseDTO {

    private Long submissionId;

    private Long assignmentId;
    private String assignmentTitle;

    private String fileUrl;

    private LocalDateTime submissionDate;
    private String status;

    private Integer marks;
    private String feedback;
}
