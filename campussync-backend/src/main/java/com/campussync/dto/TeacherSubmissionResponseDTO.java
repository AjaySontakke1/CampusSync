package com.campussync.dto;

import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TeacherSubmissionResponseDTO {

    private Long submissionId;

    private Long assignmentId;
    private String assignmentTitle;
    private Integer maxMarks;

    private Long studentId;
    private String studentName;
    private String studentEmail;

    private LocalDateTime submissionDate;
    private String fileUrl;

    private String status;
    private Integer marks;
    private String feedback;
}
