package com.campussync.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminStudentResponseDTO {

    private Long studentId;
    private Long userId;
    private String username;
    private String email;
    private String firstName;
    private String lastName;
    private String rollNumber;
    private String registrationNumber;
    private Long courseId;
    private String courseCode;
    private String courseName;
    private Long semesterId;
    private String semesterName;
    private Long admissionCategoryId;
    private String admissionCategoryName;
    private String division;
    private int admissionYear;
    private LocalDate dateOfBirth;
    private String phone;
    private String address;
    private Long parentId;
    private String parentName;
    private boolean active;
    private boolean emailVerified;
    private boolean passwordSet;
}
