package com.campussync.dto.request;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
public class ExaminationSessionExtensionRequestDTO {

    @NotNull(message = "New registration deadline is required")
    @Future(message = "New deadline must be a future date")
    private LocalDate newEndDate;

    @NotBlank(message = "Extension reason is required")
    @Size(max = 500, message = "Reason cannot exceed 500 characters")
    private String reason;
}
