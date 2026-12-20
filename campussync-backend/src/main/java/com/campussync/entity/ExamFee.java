package com.campussync.entity;

import com.campussync.enums.ExamFeeStatus;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Stores the calculated examination fee snapshot for a submitted {@link ExaminationForm}.
 * Preserves historical rates and counts independent of later {@link ExamFeeStructure} edits.
 */
@Entity
@Table(
    name = "exam_fees",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_exam_fee_form",
            columnNames = { "examination_form_id" }
        )
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExamFee {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "exam_fee_id")
    private Long examFeeId;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "examination_form_id", nullable = false, unique = true)
    private ExaminationForm examinationForm;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "exam_fee_structure_id", nullable = false)
    private ExamFeeStructure examFeeStructure;

    @Column(name = "regular_subject_count", nullable = false)
    private int regularSubjectCount;

    @Column(name = "backlog_subject_count", nullable = false)
    private int backlogSubjectCount;

    @Column(name = "regular_subject_rate", nullable = false, precision = 10, scale = 2)
    private BigDecimal regularSubjectRate;

    @Column(name = "backlog_subject_rate", nullable = false, precision = 10, scale = 2)
    private BigDecimal backlogSubjectRate;

    @Column(name = "regular_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal regularAmount;

    @Column(name = "backlog_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal backlogAmount;

    @Column(name = "form_fee", nullable = false, precision = 10, scale = 2)
    private BigDecimal formFee;

    @Column(name = "late_fee", nullable = false, precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal lateFee = BigDecimal.ZERO;

    @Column(name = "total_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalAmount;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private ExamFeeStatus status = ExamFeeStatus.PENDING;

    @Column(name = "paid_at")
    private LocalDateTime paidAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (this.createdAt == null) {
            this.createdAt = now;
        }
        if (this.updatedAt == null) {
            this.updatedAt = now;
        }
        if (this.status == null) {
            this.status = ExamFeeStatus.PENDING;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
