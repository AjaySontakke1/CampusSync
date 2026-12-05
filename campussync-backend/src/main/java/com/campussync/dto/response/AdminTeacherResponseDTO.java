package com.campussync.dto.response;

import lombok.*;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminTeacherResponseDTO {

    private Long teacherId;
    private Long userId;

    private String username;
    private String email;
    private String firstName;
    private String lastName;

    private String employeeId;

    private Long departmentId;
    private String departmentName;
    private String departmentCode;

    private String designation;
    private LocalDate joiningDate;
    private String phone;
    private String qualification;

    private boolean active;
    private boolean emailVerified;
    private boolean passwordSet;
}
