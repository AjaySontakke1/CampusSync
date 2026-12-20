package com.campussync.service;

import com.campussync.dto.response.ExamFeeBreakdownResponseDTO;
import com.campussync.entity.ExamFee;
import com.campussync.entity.ExamFeeStructure;
import com.campussync.entity.ExaminationForm;
import com.campussync.entity.ExaminationFormSubject;
import com.campussync.entity.ExaminationSession;
import com.campussync.enums.ExamFeeStatus;
import com.campussync.enums.ExaminationSubjectCategory;
import com.campussync.enums.RegistrationPhase;
import com.campussync.exception.ResourceNotFoundException;
import com.campussync.repository.ExamFeeRepository;
import com.campussync.repository.ExamFeeStructureRepository;
import com.campussync.repository.ExaminationFormSubjectRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * Calculates, stores, recalculates, and exposes itemized examination fee breakdowns
 * based on the subjects recorded on an {@link ExaminationForm}.
 */
@Service
@RequiredArgsConstructor
public class ExamFeeCalculationService {

    private final ExamFeeRepository examFeeRepository;
    private final ExamFeeStructureRepository examFeeStructureRepository;
    private final ExaminationFormSubjectRepository formSubjectRepository;

    /**
     * Ensures an active {@link ExamFeeStructure} exists before allowing form submission.
     */
    @Transactional(readOnly = true)
    public ExamFeeStructure requireActiveFeeStructure(ExaminationSession session) {
        return examFeeStructureRepository
                .findByExaminationSessionAndActiveTrue(session)
                .orElseThrow(() ->
                        new IllegalStateException(
                                "Examination fee structure is not configured for this session"
                        )
                );
    }

    /**
     * Generates and persists the initial {@link ExamFee} snapshot for a newly submitted form.
     */
    @Transactional
    public ExamFeeBreakdownResponseDTO generateExamFee(ExaminationForm form) {

        if (examFeeRepository.existsByExaminationForm(form)) {
            throw new IllegalStateException(
                    "Exam fee is already generated for this examination form"
            );
        }

        ExamFeeStructure structure =
                requireActiveFeeStructure(form.getExaminationSession());

        BigDecimal lateFee = (form.getRegistrationPhase() == RegistrationPhase.LATE
                && form.getExaminationSession().getLateFee() != null)
                ? form.getExaminationSession().getLateFee()
                : BigDecimal.ZERO;

        ExamFee examFee = ExamFee.builder()
                .examinationForm(form)
                .examFeeStructure(structure)
                .lateFee(lateFee)
                .status(ExamFeeStatus.PENDING)
                .build();

        applyCalculation(
                examFee,
                form,
                structure.getRegularSubjectFee(),
                structure.getBacklogSubjectFee(),
                structure.getFormFee()
        );

        ExamFee saved = examFeeRepository.save(examFee);
        return mapToResponse(saved);
    }

    /**
     * Recalculates an unpaid {@link ExamFee} when form subjects or categories change.
     * Preserves the snapshotted rates stored on the fee record and blocks paid fees.
     */
    @Transactional
    public ExamFeeBreakdownResponseDTO recalculateExamFee(ExaminationForm form) {

        ExamFee examFee = examFeeRepository.findByExaminationForm(form).orElse(null);
        if (examFee == null) {
            return generateExamFee(form);
        }

        if (examFee.getStatus() == ExamFeeStatus.PAID) {
            throw new IllegalStateException(
                    "Examination fee cannot be recalculated after successful payment"
            );
        }

        applyCalculation(
                examFee,
                form,
                examFee.getRegularSubjectRate(),
                examFee.getBacklogSubjectRate(),
                examFee.getFormFee()
        );

        ExamFee updated = examFeeRepository.save(examFee);
        return mapToResponse(updated);
    }

    /**
     * Returns the itemized fee breakdown for a given examination form.
     */
    @Transactional(readOnly = true)
    public ExamFeeBreakdownResponseDTO getFeeBreakdownByFormId(Long examinationFormId) {
        ExamFee examFee = findByFormId(examinationFormId);
        return mapToResponse(examFee);
    }

    /**
     * Returns the itemized fee breakdown for the authenticated student's own form.
     */
    @Transactional(readOnly = true)
    public ExamFeeBreakdownResponseDTO getStudentFeeBreakdown(
            Long examinationFormId,
            String studentEmail) {

        ExamFee examFee = findByFormId(examinationFormId);
        ExaminationForm form = examFee.getExaminationForm();

        if (form.getStudent() == null
                || form.getStudent().getUser() == null
                || !form.getStudent().getUser().getEmail().equals(studentEmail)) {
            throw new AccessDeniedException(
                    "You can only view fee breakdowns for your own examination forms"
            );
        }

        return mapToResponse(examFee);
    }

    private ExamFee findByFormId(Long examinationFormId) {
        return examFeeRepository
                .findByExaminationForm_ExaminationFormId(examinationFormId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Examination fee not found for form: " + examinationFormId
                        )
                );
    }

    private void applyCalculation(
            ExamFee examFee,
            ExaminationForm form,
            BigDecimal regularRate,
            BigDecimal backlogRate,
            BigDecimal formFee) {

        List<ExaminationFormSubject> subjects =
                formSubjectRepository
                        .findByExaminationFormOrderBySubjectSubjectNameAsc(form);

        int regularCount = 0;
        int backlogCount = 0;

        for (ExaminationFormSubject subject : subjects) {
            if (subject.getSubjectCategory() == ExaminationSubjectCategory.REGULAR) {
                regularCount++;
            } else if (subject.getSubjectCategory() == ExaminationSubjectCategory.BACKLOG) {
                backlogCount++;
            }
        }

        BigDecimal regularAmount =
                regularRate.multiply(BigDecimal.valueOf(regularCount));
        BigDecimal backlogAmount =
                backlogRate.multiply(BigDecimal.valueOf(backlogCount));
        BigDecimal lateFee = examFee.getLateFee() != null
                ? examFee.getLateFee()
                : BigDecimal.ZERO;

        BigDecimal totalAmount = regularAmount
                .add(backlogAmount)
                .add(formFee)
                .add(lateFee);

        examFee.setRegularSubjectCount(regularCount);
        examFee.setBacklogSubjectCount(backlogCount);
        examFee.setRegularSubjectRate(regularRate);
        examFee.setBacklogSubjectRate(backlogRate);
        examFee.setRegularAmount(regularAmount);
        examFee.setBacklogAmount(backlogAmount);
        examFee.setFormFee(formFee);
        examFee.setTotalAmount(totalAmount);
    }

    private ExamFeeBreakdownResponseDTO mapToResponse(ExamFee examFee) {
        ExaminationForm form = examFee.getExaminationForm();
        ExaminationSession session = form.getExaminationSession();

        return ExamFeeBreakdownResponseDTO.builder()
                .examFeeId(examFee.getExamFeeId())
                .examinationFormId(form.getExaminationFormId())
                .examinationSessionId(session.getExaminationSessionId())
                .examinationName(session.getExaminationName())
                .regularSubjectCount(examFee.getRegularSubjectCount())
                .regularSubjectRate(examFee.getRegularSubjectRate())
                .regularAmount(examFee.getRegularAmount())
                .backlogSubjectCount(examFee.getBacklogSubjectCount())
                .backlogSubjectRate(examFee.getBacklogSubjectRate())
                .backlogAmount(examFee.getBacklogAmount())
                .formFee(examFee.getFormFee())
                .lateFee(examFee.getLateFee())
                .totalAmount(examFee.getTotalAmount())
                .status(examFee.getStatus())
                .paidAt(examFee.getPaidAt())
                .createdAt(examFee.getCreatedAt())
                .updatedAt(examFee.getUpdatedAt())
                .build();
    }
}
