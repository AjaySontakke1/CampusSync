package com.campussync.dto.response;

import com.campussync.enums.ExamType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalTime;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExamScheduleResponseDTO {

    private Long examId;

    private String title;

    private ExamType examType;

    private Long courseId;
    private String courseName;

    private Long semesterId;
    private String semesterName;

    private Long subjectId;
    private String subjectName;
    private String subjectCode;

    private Long academicYearId;
    private String academicYear;

    private Long examinationSessionId;

    private String division;

    private LocalDate examDate;

    private LocalTime startTime;
    private LocalTime endTime;

    private String roomNumber;

    private Integer maxMarks;

    private boolean active;
}
