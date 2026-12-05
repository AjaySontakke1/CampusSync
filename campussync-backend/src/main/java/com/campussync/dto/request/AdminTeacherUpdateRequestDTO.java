package com.campussync.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminTeacherUpdateRequestDTO {

    @NotBlank
    @Size(max = 100)
    private String employeeId;

    @NotNull
    private Long departmentId;

    @NotBlank
    @Size(max = 100)
    private String designation;

    private LocalDate joiningDate;

    @Size(max = 15)
    private String phone;

    @Size(max = 255)
    private String qualification;

    @NotBlank
    @Size(max = 50)
    private String firstName;

    @NotBlank
    @Size(max = 50)
    private String lastName;
}
