package com.campussync.entity;

import com.campussync.enums.ExamSessionStatus;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(
    name = "examination_sessions",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_exam_session_name_semester_year",
            columnNames = {
                "examination_name",
                "semester_id",
                "academic_year_id"
            }
        )
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExaminationSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "examination_session_id")
    private Long examinationSessionId;

    @Column(nullable = false, length = 150)
    private String examinationName;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "semester_id", nullable = false)
    private Semester semester;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "academic_year_id", nullable = false)
    private AcademicYear academicYear;

    @Column(nullable = false)
    private LocalDate formStartDate;

    @Column(nullable = false)
    private LocalDate formEndDate;

    // Late registration configuration
    @Column(name = "late_start_date")
    private LocalDate lateStartDate;

    @Column(name = "late_end_date")
    private LocalDate lateEndDate;

    @Column(name = "late_fee", nullable = false, precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal lateFee = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private ExamSessionStatus status = ExamSessionStatus.DRAFT;
}
