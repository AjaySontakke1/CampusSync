package com.campussync.entity;

import com.campussync.enums.ResultCorrectionRequestStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "exam_result_correction_requests",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_result_correction_request_number",
            columnNames = "request_number"
        ),
        @UniqueConstraint(
            name = "uk_physical_application_number",
            columnNames = "physical_application_number"
        )
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExamResultCorrectionRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "request_id")
    private Long requestId;

    @Column(
        name = "request_number",
        nullable = false,
        unique = true,
        length = 50
    )
    private String requestNumber;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "exam_result_id", nullable = false)
    private ExamResult examResult;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @Column(name = "description", nullable = false, length = 2000)
    private String description;

    @Column(
        name = "physical_application_number",
        nullable = false,
        length = 100
    )
    private String physicalApplicationNumber;

    @Column(name = "received_date", nullable = false)
    private LocalDate receivedDate;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "registered_by_user_id", nullable = false)
    private User registeredBy;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private ResultCorrectionRequestStatus status =
            ResultCorrectionRequestStatus.PENDING;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by_user_id")
    private User reviewedBy;

    @Column(name = "review_remarks", length = 1000)
    private String reviewRemarks;

    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        if (receivedDate == null) {
            receivedDate = LocalDate.now();
        }
        if (status == null) {
            status = ResultCorrectionRequestStatus.PENDING;
        }
    }
}
