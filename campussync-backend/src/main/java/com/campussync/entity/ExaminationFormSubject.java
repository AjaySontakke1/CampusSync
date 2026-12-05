package com.campussync.entity;

import com.campussync.enums.ExaminationSubjectCategory;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(
    name = "examination_form_subjects",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_form_subject",
            columnNames = {
                "examination_form_id",
                "subject_id"
            }
        )
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExaminationFormSubject {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "form_subject_id")
    private Long formSubjectId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "examination_form_id", nullable = false)
    private ExaminationForm examinationForm;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "original_semester_id", nullable = false)
    private Semester originalSemester;

    @Enumerated(EnumType.STRING)
    @Column(name = "subject_category", nullable = false)
    private ExaminationSubjectCategory subjectCategory;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
