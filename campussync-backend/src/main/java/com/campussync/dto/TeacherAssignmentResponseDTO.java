package com.campussync.dto;

import lombok.*;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TeacherAssignmentResponseDTO {

    private Long assignmentId;

    private String title;
    private String description;

    private Long teacherSubjectAssignmentId;

    private Long subjectId;
    private String subjectName;
    private String subjectCode;

    private Long courseId;
    private String courseName;

    private Long semesterId;
    private String semesterName;

    private Long academicYearId;

    private String division;

    private LocalDate assignedDate;
    private LocalDate dueDate;

    private Integer maxMarks;
    private String attachmentUrl;

    private boolean active;
}
