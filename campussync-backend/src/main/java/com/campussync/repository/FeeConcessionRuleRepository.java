package com.campussync.repository;

import com.campussync.entity.AdmissionCategory;
import com.campussync.entity.FeeConcessionRule;
import com.campussync.entity.FeeStructure;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FeeConcessionRuleRepository
        extends JpaRepository<FeeConcessionRule, Long> {

    Optional<FeeConcessionRule> findByAdmissionCategoryAndFeeStructure(
            AdmissionCategory admissionCategory,
            FeeStructure feeStructure
    );

    List<FeeConcessionRule> findByActiveTrue();

    List<FeeConcessionRule> findByAdmissionCategoryAndActiveTrue(
            AdmissionCategory admissionCategory
    );

    boolean existsByAdmissionCategoryAndFeeStructure(
            AdmissionCategory admissionCategory,
            FeeStructure feeStructure
    );
}
