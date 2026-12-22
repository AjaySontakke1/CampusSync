package com.campussync.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class ExamMarksEntryRequestDTO {

    @NotNull(message = "Student ID is required")
    @Positive(message = "Student ID must be positive")
    private Long studentId;

    @Min(value = 0, message = "Marks obtained cannot be negative")
    private Integer marksObtained;

    private boolean absent;

    @Size(max = 1000, message = "Remarks cannot exceed 1000 characters")
    private String remarks;
}
