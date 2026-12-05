package com.campussync.dto.response;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class AdminClassTeacherAssignmentResponseDTO {

    private Long assignmentId;

    private Long teacherId;
    private String teacherName;
    private String employeeId;

    private Long courseId;
    private String courseName;

    private Long semesterId;
    private String semesterName;

    private Long academicYearId;
    private String academicYearName;

    private String division;

    private boolean active;

    private LocalDateTime assignedAt;
}
