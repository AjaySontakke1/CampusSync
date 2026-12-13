package com.campussync.service;

import com.campussync.dto.request.ExamPaymentInitiationRequestDTO;
import com.campussync.dto.response.ExamPaymentHistoryResponseDTO;
import com.campussync.dto.response.ExamPaymentResponseDTO;
import com.campussync.entity.ExamFee;
import com.campussync.entity.ExamPayment;
import com.campussync.entity.ExaminationForm;
import com.campussync.enums.ExamFeeStatus;
import com.campussync.enums.ExaminationFormStatus;
import com.campussync.enums.PaymentStatus;
import com.campussync.exception.ResourceNotFoundException;
import com.campussync.repository.ExamFeeRepository;
import com.campussync.repository.ExamPaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Manages examination fee payment initiation attempts and student payment history.
 * Uses pessimistic locking on {@link ExamFee} to prevent concurrent pending/duplicate attempts.
 */
@Service
@RequiredArgsConstructor
public class ExamPaymentService {

    private static final String DEFAULT_GATEWAY = "RAZORPAY";

    private final ExamFeeRepository examFeeRepository;
    private final ExamPaymentRepository examPaymentRepository;

    @Transactional
    public ExamPaymentResponseDTO initiatePayment(
            Long formId,
            ExamPaymentInitiationRequestDTO request,
            String studentEmail) {

        ExamFee examFee = examFeeRepository
                .findByExaminationFormIdForUpdate(formId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Examination fee not found for form: " + formId
                        )
                );

        ExaminationForm form = examFee.getExaminationForm();
        validateStudentOwnership(form, studentEmail);

        if (form.getStatus() != ExaminationFormStatus.SUBMITTED) {
            throw new IllegalStateException(
                    "Examination fee payment can only be initiated for submitted forms"
            );
        }

        if (examFee.getStatus() == ExamFeeStatus.PAID
                || examPaymentRepository.existsByExamFeeAndStatus(
                        examFee, PaymentStatus.SUCCESS)) {
            throw new IllegalStateException(
                    "Examination fee has already been paid"
            );
        }

        if (examFee.getTotalAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalStateException(
                    "No payable examination fee amount due"
            );
        }

        if (examPaymentRepository.existsByExamFeeAndStatus(
                examFee, PaymentStatus.PENDING)) {
            throw new IllegalStateException(
                    "A pending payment attempt already exists for this examination form"
            );
        }

        String paymentMethod = (request != null
                && request.getPaymentMethod() != null
                && !request.getPaymentMethod().isBlank())
                ? request.getPaymentMethod().trim().toUpperCase()
                : DEFAULT_GATEWAY;

        ExamPayment payment = ExamPayment.builder()
                .examFee(examFee)
                .transactionReference(generateTransactionReference())
                .gatewayName(DEFAULT_GATEWAY)
                .amount(examFee.getTotalAmount())
                .paymentMethod(paymentMethod)
                .status(PaymentStatus.PENDING)
                .build();

        ExamPayment saved = examPaymentRepository.save(payment);
        return mapToResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<ExamPaymentHistoryResponseDTO> getStudentPaymentHistory(
            Long formId,
            String studentEmail) {

        ExamFee examFee = examFeeRepository
                .findByExaminationForm_ExaminationFormId(formId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Examination fee not found for form: " + formId
                        )
                );

        validateStudentOwnership(examFee.getExaminationForm(), studentEmail);

        return examPaymentRepository
                .findByExamFeeOrderByInitiatedAtDesc(examFee)
                .stream()
                .map(this::mapToHistoryResponse)
                .toList();
    }

    private void validateStudentOwnership(
            ExaminationForm form,
            String studentEmail) {

        if (form.getStudent() == null
                || form.getStudent().getUser() == null
                || !form.getStudent().getUser().getEmail().equals(studentEmail)) {
            throw new AccessDeniedException(
                    "You can only access examination payments for your own forms"
            );
        }
    }

    private String generateTransactionReference() {
        return "EXAMPAY-"
                + UUID.randomUUID().toString()
                        .replace("-", "")
                        .substring(0, 16)
                        .toUpperCase();
    }

    private ExamPaymentResponseDTO mapToResponse(ExamPayment payment) {
        ExamFee examFee = payment.getExamFee();
        return ExamPaymentResponseDTO.builder()
                .examPaymentId(payment.getExamPaymentId())
                .examFeeId(examFee.getExamFeeId())
                .examinationFormId(examFee.getExaminationForm().getExaminationFormId())
                .transactionReference(payment.getTransactionReference())
                .gatewayName(payment.getGatewayName())
                .gatewayOrderId(payment.getGatewayOrderId())
                .gatewayTransactionId(payment.getGatewayTransactionId())
                .amount(payment.getAmount())
                .paymentMethod(payment.getPaymentMethod())
                .status(payment.getStatus())
                .initiatedAt(payment.getInitiatedAt())
                .completedAt(payment.getCompletedAt())
                .failureReason(payment.getFailureReason())
                .build();
    }

    private ExamPaymentHistoryResponseDTO mapToHistoryResponse(ExamPayment payment) {
        return ExamPaymentHistoryResponseDTO.builder()
                .examPaymentId(payment.getExamPaymentId())
                .transactionReference(payment.getTransactionReference())
                .gatewayName(payment.getGatewayName())
                .gatewayOrderId(payment.getGatewayOrderId())
                .gatewayTransactionId(payment.getGatewayTransactionId())
                .amount(payment.getAmount())
                .paymentMethod(payment.getPaymentMethod())
                .status(payment.getStatus())
                .initiatedAt(payment.getInitiatedAt())
                .completedAt(payment.getCompletedAt())
                .failureReason(payment.getFailureReason())
                .build();
    }
}
