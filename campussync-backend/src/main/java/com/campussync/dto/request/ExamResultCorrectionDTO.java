package com.campussync.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class ExamResultCorrectionDTO {

    @NotNull(message = "New marks are required")
    private Integer newMarks;

    @NotBlank(message = "Correction reason is required")
    @Size(max = 1000, message = "Reason cannot exceed 1000 characters")
    private String correctionReason;
}
