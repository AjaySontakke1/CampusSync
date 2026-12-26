package com.campussync.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "exam_result_correction_history")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExamResultCorrectionHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "history_id")
    private Long historyId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "exam_result_id", nullable = false)
    private ExamResult examResult;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "correction_request_id", nullable = false)
    private ExamResultCorrectionRequest correctionRequest;

    @Column(name = "old_marks")
    private Integer oldMarks;

    @Column(name = "new_marks")
    private Integer newMarks;

    @Column(name = "old_grade", length = 5)
    private String oldGrade;

    @Column(name = "new_grade", length = 5)
    private String newGrade;

    @Column(name = "old_status", length = 20)
    private String oldStatus;

    @Column(name = "new_status", length = 20)
    private String newStatus;

    @Column(name = "correction_reason", nullable = false, length = 1000)
    private String correctionReason;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "corrected_by_user_id", nullable = false)
    private User correctedBy;

    @Column(name = "corrected_at", nullable = false, updatable = false)
    private LocalDateTime correctedAt;

    @PrePersist
    protected void onCreate() {
        if (correctedAt == null) {
            correctedAt = LocalDateTime.now();
        }
    }
}
