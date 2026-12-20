package com.campussync.dto.request;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
public class ExaminationSessionRequestDTO {

    @NotBlank(message = "Examination name is required")
    @Size(max = 150, message = "Examination name cannot exceed 150 characters")
    private String examinationName;

    @NotNull(message = "Semester ID is required")
    @Positive(message = "Semester ID must be positive")
    private Long semesterId;

    @NotNull(message = "Academic year ID is required")
    @Positive(message = "Academic year ID must be positive")
    private Long academicYearId;

    @NotNull(message = "Form start date is required")
    @FutureOrPresent(message = "Form start date cannot be in the past")
    private LocalDate formStartDate;

    @NotNull(message = "Form end date is required")
    @FutureOrPresent(message = "Form end date cannot be in the past")
    private LocalDate formEndDate;
}
