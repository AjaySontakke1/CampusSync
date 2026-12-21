package com.campussync.entity;

import com.campussync.enums.HallTicketStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(
    name = "hall_tickets",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_hall_ticket_student_session",
            columnNames = {"student_id", "examination_session_id"}
        )
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HallTicket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "hall_ticket_id")
    private Long hallTicketId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "examination_session_id", nullable = false)
    private ExaminationSession examinationSession;

    @Column(name = "hall_ticket_number", nullable = false, unique = true, length = 50)
    private String hallTicketNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private HallTicketStatus status = HallTicketStatus.GENERATED;

    @Column(name = "generated_at", nullable = false)
    private LocalDateTime generatedAt;

    @Column(name = "published_at")
    private LocalDateTime publishedAt;

    @PrePersist
    protected void onCreate() {
        if (generatedAt == null) {
            generatedAt = LocalDateTime.now();
        }
        if (status == null) {
            status = HallTicketStatus.GENERATED;
        }
    }
}
