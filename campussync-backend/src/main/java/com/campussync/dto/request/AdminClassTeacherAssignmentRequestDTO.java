package com.campussync.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AdminClassTeacherAssignmentRequestDTO {

    @NotNull
    @Positive
    private Long teacherId;

    @NotNull
    @Positive
    private Long courseId;

    @NotNull
    @Positive
    private Long semesterId;

    @NotNull
    @Positive
    private Long academicYearId;

    @NotBlank
    @Size(max = 20)
    private String division;
}
