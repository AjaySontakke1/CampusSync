package com.campussync.entity;

import com.campussync.enums.ConcessionType;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "fee_concession_rules",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_category_fee_structure",
            columnNames = {"admission_category_id", "fee_structure_id"}
        )
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FeeConcessionRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "rule_id")
    private Long ruleId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "admission_category_id", nullable = false)
    private AdmissionCategory admissionCategory;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "fee_structure_id", nullable = false)
    private FeeStructure feeStructure;

    @Enumerated(EnumType.STRING)
    @Column(name = "concession_type", nullable = false, length = 20)
    private ConcessionType concessionType;

    @Column(name = "concession_value", nullable = false, precision = 10, scale = 2)
    private BigDecimal concessionValue;

    @Column(name = "active", nullable = false)
    @Builder.Default
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
