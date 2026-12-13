package com.campussync.service;

import com.campussync.dto.request.ExamFeeStructureRequestDTO;
import com.campussync.dto.response.ExamFeeStructureResponseDTO;
import com.campussync.entity.ExamFeeStructure;
import com.campussync.entity.ExaminationSession;
import com.campussync.enums.ExamSessionStatus;
import com.campussync.exception.ResourceNotFoundException;
import com.campussync.repository.ExamFeeStructureRepository;
import com.campussync.repository.ExaminationSessionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Manages examination fee configurations scoped to {@link ExaminationSession} records.
 */
@Service
@RequiredArgsConstructor
public class ExamFeeStructureService {

    private final ExamFeeStructureRepository examFeeStructureRepository;
    private final ExaminationSessionRepository examinationSessionRepository;

    @Transactional
    public ExamFeeStructureResponseDTO createFeeStructure(
            ExamFeeStructureRequestDTO request) {

        ExaminationSession session =
                examinationSessionRepository
                        .findById(request.getExaminationSessionId())
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Examination session not found"
                                )
                        );

        validateSessionDraft(session);

        BigDecimal regularFee = validateNonNegativeAmount(
                request.getRegularSubjectFee(),
                "Regular subject fee",
                false
        );
        BigDecimal backlogFee = validateNonNegativeAmount(
                request.getBacklogSubjectFee(),
                "Backlog subject fee",
                false
        );
        BigDecimal formFee = validateNonNegativeAmount(
                request.getFormFee(),
                "Form fee",
                true
        );

        // Preserve one-to-one uniqueness per session while allowing re-configuration
        // if an earlier DRAFT configuration was deactivated.
        ExamFeeStructure structure =
                examFeeStructureRepository
                        .findByExaminationSession(session)
                        .map(existing -> {
                            if (existing.isActive()) {
                                throw new IllegalStateException(
                                        "Exam fee structure already exists for this examination session"
                                );
                            }
                            existing.setRegularSubjectFee(regularFee);
                            existing.setBacklogSubjectFee(backlogFee);
                            existing.setFormFee(formFee);
                            existing.setActive(true);
                            return existing;
                        })
                        .orElseGet(() ->
                                ExamFeeStructure.builder()
                                        .examinationSession(session)
                                        .regularSubjectFee(regularFee)
                                        .backlogSubjectFee(backlogFee)
                                        .formFee(formFee)
                                        .active(true)
                                        .build()
                        );

        ExamFeeStructure saved = examFeeStructureRepository.save(structure);
        return mapToResponse(saved);
    }

    @Transactional(readOnly = true)
    public ExamFeeStructureResponseDTO getFeeStructureBySession(
            Long examinationSessionId) {

        ExaminationSession session =
                examinationSessionRepository
                        .findById(examinationSessionId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Examination session not found"
                                )
                        );

        ExamFeeStructure structure =
                examFeeStructureRepository
                        .findByExaminationSessionAndActiveTrue(session)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Active exam fee structure not found for session: "
                                                + examinationSessionId
                                )
                        );

        return mapToResponse(structure);
    }

    @Transactional
    public ExamFeeStructureResponseDTO updateFeeStructure(
            Long examFeeStructureId,
            ExamFeeStructureRequestDTO request) {

        ExamFeeStructure structure =
                examFeeStructureRepository
                        .findById(examFeeStructureId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Exam fee structure not found"
                                )
                        );

        if (!structure.isActive()) {
            throw new IllegalStateException(
                    "Inactive exam fee structure cannot be updated"
            );
        }

        if (request.getExaminationSessionId() != null
                && !Objects.equals(
                        structure.getExaminationSession().getExaminationSessionId(),
                        request.getExaminationSessionId())) {
            throw new IllegalArgumentException(
                    "Cannot change examination session of an existing exam fee structure"
            );
        }

        validateSessionDraft(structure.getExaminationSession());

        structure.setRegularSubjectFee(
                validateNonNegativeAmount(
                        request.getRegularSubjectFee(),
                        "Regular subject fee",
                        false
                )
        );
        structure.setBacklogSubjectFee(
                validateNonNegativeAmount(
                        request.getBacklogSubjectFee(),
                        "Backlog subject fee",
                        false
                )
        );
        structure.setFormFee(
                validateNonNegativeAmount(
                        request.getFormFee(),
                        "Form fee",
                        true
                )
        );

        ExamFeeStructure updated = examFeeStructureRepository.save(structure);
        return mapToResponse(updated);
    }

    @Transactional
    public void deactivateFeeStructure(Long examFeeStructureId) {

        ExamFeeStructure structure =
                examFeeStructureRepository
                        .findById(examFeeStructureId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Exam fee structure not found"
                                )
                        );

        if (!structure.isActive()) {
            throw new IllegalStateException(
                    "Exam fee structure is already inactive"
            );
        }

        validateSessionDraft(structure.getExaminationSession());

        structure.setActive(false);
        examFeeStructureRepository.save(structure);
    }

    private void validateSessionDraft(ExaminationSession session) {
        if (session.getStatus() != ExamSessionStatus.DRAFT) {
            throw new IllegalStateException(
                    "Exam fee structure can only be modified while session status is DRAFT"
            );
        }
    }

    private BigDecimal validateNonNegativeAmount(
            BigDecimal amount,
            String fieldName,
            boolean defaultZeroIfNull) {

        if (amount == null) {
            if (defaultZeroIfNull) {
                return BigDecimal.ZERO;
            }
            throw new IllegalArgumentException(fieldName + " is required");
        }

        if (amount.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(fieldName + " cannot be negative");
        }

        return amount;
    }

    private ExamFeeStructureResponseDTO mapToResponse(
            ExamFeeStructure structure) {

        ExaminationSession session = structure.getExaminationSession();

        return ExamFeeStructureResponseDTO.builder()
                .examFeeStructureId(structure.getExamFeeStructureId())
                .examinationSessionId(session.getExaminationSessionId())
                .examinationName(session.getExaminationName())
                .sessionStatus(session.getStatus())
                .regularSubjectFee(structure.getRegularSubjectFee())
                .backlogSubjectFee(structure.getBacklogSubjectFee())
                .formFee(structure.getFormFee())
                .active(structure.isActive())
                .createdAt(structure.getCreatedAt())
                .updatedAt(structure.getUpdatedAt())
                .build();
    }
}
