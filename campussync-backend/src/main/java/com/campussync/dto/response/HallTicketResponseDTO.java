package com.campussync.dto.response;

import com.campussync.enums.HallTicketStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HallTicketResponseDTO {

    private Long hallTicketId;

    private String hallTicketNumber;

    private HallTicketStatus status;

    private Long studentId;

    private String studentName;

    private String rollNumber;

    private String registrationNumber;

    private String examinationSession;

    private String courseName;

    private String semesterName;

    private LocalDateTime generatedAt;

    private LocalDateTime publishedAt;

    private List<ExamScheduleResponseDTO> examinations;
}
