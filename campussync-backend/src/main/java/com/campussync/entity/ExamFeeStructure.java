package com.campussync.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Configures examination fee rates for a single {@link ExaminationSession}.
 * Kept separate from tuition {@link FeeStructure} records.
 */
@Entity
@Table(
    name = "exam_fee_structures",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_exam_fee_structure_session",
            columnNames = { "examination_session_id" }
        )
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExamFeeStructure {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "exam_fee_structure_id")
    private Long examFeeStructureId;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "examination_session_id", nullable = false, unique = true)
    private ExaminationSession examinationSession;

    @Column(name = "regular_subject_fee", nullable = false, precision = 10, scale = 2)
    private BigDecimal regularSubjectFee;

    @Column(name = "backlog_subject_fee", nullable = false, precision = 10, scale = 2)
    private BigDecimal backlogSubjectFee;

    @Column(name = "form_fee", nullable = false, precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal formFee = BigDecimal.ZERO;

    @Column(name = "active", nullable = false)
    @Builder.Default
    private boolean active = true;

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
        if (this.formFee == null) {
            this.formFee = BigDecimal.ZERO;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
