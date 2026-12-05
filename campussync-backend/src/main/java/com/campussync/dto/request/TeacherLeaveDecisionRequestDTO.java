package com.campussync.dto.request;

import com.campussync.enums.LeaveStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TeacherLeaveDecisionRequestDTO {

    @NotNull(message = "Decision is required")
    private LeaveStatus decision;

    @NotBlank(message = "Remarks are required")
    @Size(max = 1000, message = "Remarks cannot exceed 1000 characters")
    private String remarks;
}
