package com.campussync.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExamStudentResponseDTO {

    private Long studentId;
    private String rollNumber;
    private String registrationNumber;
    private String studentName;
    private String email;
    private String division;
    private boolean marksAlreadyEntered;
}
