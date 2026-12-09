package com.campussync.entity;

import com.campussync.enums.ExaminationSubjectAuditAction;
import com.campussync.enums.ExaminationSubjectCategory;

import jakarta.persistence.*;

import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "examination_form_subject_audits")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExaminationFormSubjectAudit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "audit_id")
    private Long auditId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "examination_form_id", nullable = false)
    private ExaminationForm examinationForm;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    // Snapshot of the form-subject record, even after removal.
    @Column(name = "form_subject_id")
    private Long formSubjectId;

    @Enumerated(EnumType.STRING)
    @Column(name = "action", nullable = false, length = 30)
    private ExaminationSubjectAuditAction action;

    @Enumerated(EnumType.STRING)
    @Column(name = "old_category", length = 20)
    private ExaminationSubjectCategory oldCategory;

    @Enumerated(EnumType.STRING)
    @Column(name = "new_category", length = 20)
    private ExaminationSubjectCategory newCategory;

    @Column(name = "reason", nullable = false, length = 1000)
    private String reason;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "performed_by", nullable = false)
    private User performedBy;

    @Column(name = "performed_at", nullable = false, updatable = false)
    private LocalDateTime performedAt;

    @PrePersist
    protected void onCreate() {
        if (performedAt == null) {
            performedAt = LocalDateTime.now();
        }
    }
}
