package com.campussync.dto.response;

import lombok.*;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StudentProfileResponseDTO {

    // Student information
    private Long studentId;
    private String rollNumber;
    private String registrationNumber;

    // User information
    private Long userId;
    private String username;
    private String firstName;
    private String lastName;
    private String email;
    private boolean active;
    private boolean emailVerified;

    // Academic information
    private Long courseId;
    private String courseName;
    private String courseCode;

    private Long semesterId;
    private String semesterName;

    private String division;
    private Integer admissionYear;

    // Personal information
    private LocalDate dateOfBirth;
    private String phone;
    private String address;

    // Parent information (optional)
    private Long parentId;
    private String parentName;
    private String parentEmail;
}
