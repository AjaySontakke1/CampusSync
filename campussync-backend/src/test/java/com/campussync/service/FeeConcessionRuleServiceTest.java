package com.campussync.service;

import com.campussync.dto.request.FeeConcessionRuleRequestDTO;
import com.campussync.dto.response.FeeConcessionRuleResponseDTO;
import com.campussync.entity.AdmissionCategory;
import com.campussync.entity.FeeConcessionRule;
import com.campussync.entity.FeeStructure;
import com.campussync.enums.ConcessionType;
import com.campussync.repository.AdmissionCategoryRepository;
import com.campussync.repository.FeeConcessionRuleRepository;
import com.campussync.repository.FeeStructureRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FeeConcessionRuleServiceTest {

    @Mock
    private FeeConcessionRuleRepository ruleRepository;

    @Mock
    private AdmissionCategoryRepository categoryRepository;

    @Mock
    private FeeStructureRepository feeStructureRepository;

    @InjectMocks
    private FeeConcessionRuleService service;

    private AdmissionCategory obcCategory;
    private FeeStructure feeStructure;

    @BeforeEach
    void setUp() {
        obcCategory = AdmissionCategory.builder()
                .categoryId(2L)
                .categoryCode("OBC")
                .categoryName("Other Backward Class")
                .requiresSupportingDocument(true)
                .active(true)
                .build();

        feeStructure = FeeStructure.builder()
                .feeStructureId(5L)
                .amount(new BigDecimal("60000.00"))
                .dueDate(LocalDate.now().plusMonths(1))
                .active(true)
                .build();
    }

    @Test
    void createRule_fixedAmountValid_returnsSavedRule() {
        FeeConcessionRuleRequestDTO request = buildRequest(
                ConcessionType.FIXED,
                new BigDecimal("20000.00")
        );

        when(categoryRepository.findById(2L)).thenReturn(Optional.of(obcCategory));
        when(feeStructureRepository.findById(5L)).thenReturn(Optional.of(feeStructure));
        when(ruleRepository.findByAdmissionCategoryAndFeeStructure(obcCategory, feeStructure))
                .thenReturn(Optional.empty());
        when(ruleRepository.save(any(FeeConcessionRule.class)))
                .thenAnswer(invocation -> {
                    FeeConcessionRule saved = invocation.getArgument(0);
                    saved.setRuleId(10L);
                    saved.setCreatedAt(LocalDateTime.now());
                    return saved;
                });

        FeeConcessionRuleResponseDTO response = service.createRule(request);

        assertEquals(10L, response.getRuleId());
        assertEquals("OBC", response.getCategoryCode());
        assertEquals(ConcessionType.FIXED, response.getConcessionType());
        assertEquals(new BigDecimal("20000.00"), response.getConcessionValue());
        assertTrue(response.isActive());
    }

    @Test
    void createRule_percentageOver100_throwsIllegalArgument() {
        FeeConcessionRuleRequestDTO request = buildRequest(
                ConcessionType.PERCENTAGE,
                new BigDecimal("105.00")
        );

        when(categoryRepository.findById(2L)).thenReturn(Optional.of(obcCategory));
        when(feeStructureRepository.findById(5L)).thenReturn(Optional.of(feeStructure));
        when(ruleRepository.findByAdmissionCategoryAndFeeStructure(obcCategory, feeStructure))
                .thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> service.createRule(request));
        verify(ruleRepository, never()).save(any());
    }

    @Test
    void createRule_fixedExceedingFeeAmount_throwsIllegalArgument() {
        FeeConcessionRuleRequestDTO request = buildRequest(
                ConcessionType.FIXED,
                new BigDecimal("65000.00")
        );

        when(categoryRepository.findById(2L)).thenReturn(Optional.of(obcCategory));
        when(feeStructureRepository.findById(5L)).thenReturn(Optional.of(feeStructure));
        when(ruleRepository.findByAdmissionCategoryAndFeeStructure(obcCategory, feeStructure))
                .thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> service.createRule(request));
        verify(ruleRepository, never()).save(any());
    }

    @Test
    void createRule_duplicateCategoryAndFeeStructure_throwsIllegalArgument() {
        FeeConcessionRuleRequestDTO request = buildRequest(
                ConcessionType.PERCENTAGE,
                new BigDecimal("25.00")
        );

        FeeConcessionRule activeRule = FeeConcessionRule.builder()
                .ruleId(10L)
                .admissionCategory(obcCategory)
                .feeStructure(feeStructure)
                .concessionType(ConcessionType.FIXED)
                .concessionValue(new BigDecimal("10000.00"))
                .active(true)
                .build();

        when(categoryRepository.findById(2L)).thenReturn(Optional.of(obcCategory));
        when(feeStructureRepository.findById(5L)).thenReturn(Optional.of(feeStructure));
        when(ruleRepository.findByAdmissionCategoryAndFeeStructure(obcCategory, feeStructure))
                .thenReturn(Optional.of(activeRule));

        assertThrows(IllegalArgumentException.class, () -> service.createRule(request));
        verify(ruleRepository, never()).save(any());
    }

    @Test
    void createRule_inactiveExistingRule_reactivatesAndUpdates() {
        FeeConcessionRuleRequestDTO request = buildRequest(
                ConcessionType.PERCENTAGE,
                new BigDecimal("25.00")
        );

        FeeConcessionRule inactiveRule = FeeConcessionRule.builder()
                .ruleId(10L)
                .admissionCategory(obcCategory)
                .feeStructure(feeStructure)
                .concessionType(ConcessionType.FIXED)
                .concessionValue(new BigDecimal("10000.00"))
                .active(false)
                .createdAt(LocalDateTime.now().minusDays(2))
                .build();

        when(categoryRepository.findById(2L)).thenReturn(Optional.of(obcCategory));
        when(feeStructureRepository.findById(5L)).thenReturn(Optional.of(feeStructure));
        when(ruleRepository.findByAdmissionCategoryAndFeeStructure(obcCategory, feeStructure))
                .thenReturn(Optional.of(inactiveRule));
        when(ruleRepository.save(inactiveRule)).thenReturn(inactiveRule);

        FeeConcessionRuleResponseDTO response = service.createRule(request);

        assertEquals(10L, response.getRuleId());
        assertEquals(ConcessionType.PERCENTAGE, response.getConcessionType());
        assertEquals(new BigDecimal("25.00"), response.getConcessionValue());
        assertTrue(response.isActive());
    }

    @Test
    void createRule_inactiveCategory_throwsIllegalArgument() {
        obcCategory.setActive(false);
        FeeConcessionRuleRequestDTO request = buildRequest(
                ConcessionType.FIXED,
                new BigDecimal("10000.00")
        );

        when(categoryRepository.findById(2L)).thenReturn(Optional.of(obcCategory));

        assertThrows(IllegalArgumentException.class, () -> service.createRule(request));
        verify(ruleRepository, never()).save(any());
    }

    @Test
    void deactivateRule_marksInactiveWithoutDeleting() {
        FeeConcessionRule existingRule = FeeConcessionRule.builder()
                .ruleId(10L)
                .admissionCategory(obcCategory)
                .feeStructure(feeStructure)
                .concessionType(ConcessionType.FIXED)
                .concessionValue(new BigDecimal("20000.00"))
                .active(true)
                .build();

        when(ruleRepository.findById(10L)).thenReturn(Optional.of(existingRule));

        service.deactivateRule(10L);

        assertFalse(existingRule.isActive());
        verify(ruleRepository).save(existingRule);
    }

    private FeeConcessionRuleRequestDTO buildRequest(
            ConcessionType type,
            BigDecimal value) {

        FeeConcessionRuleRequestDTO dto = new FeeConcessionRuleRequestDTO();
        dto.setAdmissionCategoryId(2L);
        dto.setFeeStructureId(5L);
        dto.setConcessionType(type);
        dto.setConcessionValue(value);
        return dto;
    }
}
