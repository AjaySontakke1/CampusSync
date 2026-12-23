package com.campussync.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class ExamResultCorrectionRequestDTO {

    @NotNull(message = "Examination result ID is required")
    @Positive(message = "Examination result ID must be positive")
    private Long examResultId;

    @NotBlank(message = "Request description is required")
    @Size(max = 2000, message = "Description cannot exceed 2000 characters")
    private String description;

    @NotBlank(message = "Physical application number is required")
    @Size(max = 100, message = "Application number cannot exceed 100 characters")
    private String physicalApplicationNumber;
}
