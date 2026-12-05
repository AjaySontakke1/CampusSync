package com.campussync.dto;

import jakarta.validation.constraints.*;
import lombok.*;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TeacherAssignmentRequestDTO {

    @NotNull(message = "Teacher subject assignment ID is required")
    private Long teacherSubjectAssignmentId;

    @NotBlank(message = "Assignment title is required")
    @Size(max = 255, message = "Title cannot exceed 255 characters")
    private String title;

    @Size(max = 1000, message = "Description cannot exceed 1000 characters")
    private String description;

    @NotNull(message = "Assigned date is required")
    private LocalDate assignedDate;

    private LocalDate dueDate;

    @NotNull(message = "Maximum marks are required")
    @Min(value = 1, message = "Maximum marks must be at least 1")
    private Integer maxMarks;

    @Size(max = 500, message = "Attachment URL cannot exceed 500 characters")
    private String attachmentUrl;
}
