package com.campussync.dto.request;

import com.campussync.enums.ExaminationSubjectCategory;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AddExaminationFormSubjectRequestDTO {

    @NotNull(message = "Subject ID is required")
    private Long subjectId;

    @NotNull(message = "Subject category is required")
    private ExaminationSubjectCategory subjectCategory;

    @NotBlank(message = "Correction reason is required")
    @Size(max = 1000, message = "Reason cannot exceed 1000 characters")
    private String reason;
}
