package com.campussync.dto.request;

import com.campussync.enums.ExamType;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalTime;

@Getter
@Setter
@NoArgsConstructor
public class ExamScheduleRequestDTO {

    @NotBlank(message = "Exam title is required")
    @Size(max = 255, message = "Exam title cannot exceed 255 characters")
    private String title;

    @NotNull(message = "Exam type is required")
    private ExamType examType;

    @NotNull(message = "Course ID is required")
    @Positive(message = "Course ID must be positive")
    private Long courseId;

    @NotNull(message = "Semester ID is required")
    @Positive(message = "Semester ID must be positive")
    private Long semesterId;

    @NotNull(message = "Subject ID is required")
    @Positive(message = "Subject ID must be positive")
    private Long subjectId;

    @NotNull(message = "Academic year ID is required")
    @Positive(message = "Academic year ID must be positive")
    private Long academicYearId;

    @NotNull(message = "Examination session ID is required")
    @Positive(message = "Examination session ID must be positive")
    private Long examinationSessionId;

    @NotBlank(message = "Division is required")
    @Size(max = 20, message = "Division cannot exceed 20 characters")
    private String division;

    @NotNull(message = "Exam date is required")
    @FutureOrPresent(message = "Exam date cannot be in the past")
    private LocalDate examDate;

    @NotNull(message = "Start time is required")
    private LocalTime startTime;

    @NotNull(message = "End time is required")
    private LocalTime endTime;

    @Size(max = 50, message = "Room number cannot exceed 50 characters")
    private String roomNumber;

    @Min(value = 1, message = "Maximum marks must be at least 1")
    private Integer maxMarks;
}
