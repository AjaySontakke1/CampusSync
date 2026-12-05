package com.campussync.dto.response;

import com.campussync.enums.LeaveStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Builder
public class TeacherLeaveRequestResponseDTO {

    private Long leaveRequestId;

    private Long studentId;
    private String studentName;
    private String rollNumber;
    private String registrationNumber;
    private String studentEmail;

    private Long courseId;
    private String courseName;

    private Long semesterId;
    private String semesterName;

    private Long academicYearId;
    private String academicYearName;

    private String division;

    private LocalDate fromDate;
    private LocalDate toDate;
    private String reason;

    private LeaveStatus status;

    private LocalDateTime appliedAt;
    private LocalDateTime approvedAt;

    private String remarks;

    private Long approvedByTeacherId;
    private String approvedByTeacherName;
}
