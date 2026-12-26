package com.campussync.service;

import com.campussync.dto.request.FeeConcessionRuleRequestDTO;
import com.campussync.dto.response.FeeConcessionRuleResponseDTO;
import com.campussync.entity.AdmissionCategory;
import com.campussync.entity.FeeConcessionRule;
import com.campussync.entity.FeeStructure;
import com.campussync.enums.ConcessionType;
import com.campussync.exception.ResourceNotFoundException;
import com.campussync.repository.AdmissionCategoryRepository;
import com.campussync.repository.FeeConcessionRuleRepository;
import com.campussync.repository.FeeStructureRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Handles creation, validation, update, deactivation, and retrieval
 * of configurable category-based fee concession rules.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class FeeConcessionRuleService {

    private static final BigDecimal MAX_PERCENTAGE = new BigDecimal("100");

    private final FeeConcessionRuleRepository ruleRepository;
    private final AdmissionCategoryRepository categoryRepository;
    private final FeeStructureRepository feeStructureRepository;

    public FeeConcessionRuleResponseDTO createRule(
            FeeConcessionRuleRequestDTO request) {

        AdmissionCategory category =
                findActiveCategory(request.getAdmissionCategoryId());
        FeeStructure feeStructure =
                findActiveFeeStructure(request.getFeeStructureId());

        Optional<FeeConcessionRule> existingRule =
                ruleRepository.findByAdmissionCategoryAndFeeStructure(
                        category, feeStructure);

        if (existingRule.isPresent() && existingRule.get().isActive()) {
            throw new IllegalArgumentException(
                    "An active concession rule already exists for this admission category and fee structure");
        }

        validateConcessionValue(
                request.getConcessionType(),
                request.getConcessionValue(),
                feeStructure.getAmount()
        );

        FeeConcessionRule rule = existingRule
                .map(inactiveRule -> {
                    inactiveRule.setConcessionType(request.getConcessionType());
                    inactiveRule.setConcessionValue(request.getConcessionValue());
                    inactiveRule.setActive(true);
                    return inactiveRule;
                })
                .orElseGet(() -> FeeConcessionRule.builder()
                        .admissionCategory(category)
                        .feeStructure(feeStructure)
                        .concessionType(request.getConcessionType())
                        .concessionValue(request.getConcessionValue())
                        .active(true)
                        .build());

        return mapToResponse(ruleRepository.save(rule));
    }

    @Transactional(readOnly = true)
    public List<FeeConcessionRuleResponseDTO> getAllRules() {
        return ruleRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<FeeConcessionRuleResponseDTO> getActiveRules() {
        return ruleRepository.findByActiveTrue()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<FeeConcessionRuleResponseDTO> getActiveRulesByCategory(
            Long categoryId) {

        AdmissionCategory category = categoryRepository.findById(categoryId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Admission category not found"));

        return ruleRepository.findByAdmissionCategoryAndActiveTrue(category)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    public FeeConcessionRuleResponseDTO updateRule(
            Long ruleId,
            FeeConcessionRuleRequestDTO request) {

        FeeConcessionRule rule = findRuleOrThrow(ruleId);

        if (!rule.isActive()) {
            throw new IllegalStateException(
                    "Inactive concession rules cannot be updated");
        }

        AdmissionCategory category =
                findActiveCategory(request.getAdmissionCategoryId());
        FeeStructure feeStructure =
                findActiveFeeStructure(request.getFeeStructureId());

        boolean duplicate = ruleRepository
                .findByAdmissionCategoryAndFeeStructure(category, feeStructure)
                .filter(existing -> !existing.getRuleId().equals(ruleId))
                .isPresent();

        if (duplicate) {
            throw new IllegalArgumentException(
                    "Another concession rule already exists for this category and fee structure");
        }

        validateConcessionValue(
                request.getConcessionType(),
                request.getConcessionValue(),
                feeStructure.getAmount()
        );

        rule.setAdmissionCategory(category);
        rule.setFeeStructure(feeStructure);
        rule.setConcessionType(request.getConcessionType());
        rule.setConcessionValue(request.getConcessionValue());

        return mapToResponse(ruleRepository.save(rule));
    }

    public void deactivateRule(Long ruleId) {
        FeeConcessionRule rule = findRuleOrThrow(ruleId);
        rule.setActive(false);
        ruleRepository.save(rule);
    }

    private AdmissionCategory findActiveCategory(Long categoryId) {
        AdmissionCategory category = categoryRepository.findById(categoryId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Admission category not found"));

        if (!category.isActive()) {
            throw new IllegalArgumentException("Admission category is inactive");
        }

        return category;
    }

    private FeeStructure findActiveFeeStructure(Long feeStructureId) {
        FeeStructure feeStructure = feeStructureRepository.findById(feeStructureId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Fee structure not found"));

        if (!feeStructure.isActive()) {
            throw new IllegalArgumentException("Fee structure is inactive");
        }

        return feeStructure;
    }

    private FeeConcessionRule findRuleOrThrow(Long ruleId) {
        return ruleRepository.findById(ruleId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Fee concession rule not found"));
    }

    private void validateConcessionValue(
            ConcessionType concessionType,
            BigDecimal concessionValue,
            BigDecimal feeAmount) {

        if (concessionType == null) {
            throw new IllegalArgumentException("Concession type is required");
        }

        if (concessionValue == null
                || concessionValue.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "Concession value must be greater than zero");
        }

        if (concessionType == ConcessionType.FIXED) {
            if (concessionValue.compareTo(feeAmount) > 0) {
                throw new IllegalArgumentException(
                        "Fixed concession cannot exceed the fee structure amount");
            }
        } else if (concessionType == ConcessionType.PERCENTAGE) {
            if (concessionValue.compareTo(MAX_PERCENTAGE) > 0) {
                throw new IllegalArgumentException(
                        "Percentage concession cannot exceed 100%");
            }
        }
    }

    private FeeConcessionRuleResponseDTO mapToResponse(FeeConcessionRule rule) {
        AdmissionCategory category = rule.getAdmissionCategory();
        FeeStructure feeStructure = rule.getFeeStructure();

        return FeeConcessionRuleResponseDTO.builder()
                .ruleId(rule.getRuleId())
                .admissionCategoryId(category.getCategoryId())
                .categoryCode(category.getCategoryCode())
                .categoryName(category.getCategoryName())
                .feeStructureId(feeStructure.getFeeStructureId())
                .originalFeeAmount(feeStructure.getAmount())
                .concessionType(rule.getConcessionType())
                .concessionValue(rule.getConcessionValue())
                .active(rule.isActive())
                .createdAt(rule.getCreatedAt())
                .build();
    }
}
