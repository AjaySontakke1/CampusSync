package com.campussync.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(
    name = "admission_categories",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_admission_category_code",
            columnNames = "category_code"
        )
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdmissionCategory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "category_id")
    private Long categoryId;

    @Column(name = "category_code", nullable = false, length = 30)
    private String categoryCode;

    @Column(name = "category_name", nullable = false, length = 100)
    private String categoryName;

    @Column(name = "description", length = 500)
    private String description;

    @Column(name = "requires_supporting_document", nullable = false)
    @Builder.Default
    private boolean requiresSupportingDocument = false;

    @Column(name = "active", nullable = false)
    @Builder.Default
    private boolean active = true;
}
