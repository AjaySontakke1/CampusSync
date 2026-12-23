package com.campussync.dto.request;

import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class ExamResultCorrectionReviewRequestDTO {

    @Size(max = 1000, message = "Review remarks cannot exceed 1000 characters")
    private String reviewRemarks;
}
