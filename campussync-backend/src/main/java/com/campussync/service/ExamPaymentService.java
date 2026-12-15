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

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;

/**
 * Manages examination fee payment initiation attempts
 * and student payment history.
 *
 * Original examination fees are stored in INR.
 * PayPal payment amounts are converted into USD using
 * a configurable exchange rate.
 */
@Service
@RequiredArgsConstructor
public class ExamPaymentService {

    private static final String DEFAULT_GATEWAY = "PAYPAL";

    private static final String ORIGINAL_CURRENCY = "INR";

    private static final String GATEWAY_CURRENCY = "USD";

    private final ExamFeeRepository examFeeRepository;

    private final ExamPaymentRepository examPaymentRepository;

    @Value("${paypal.inr-to-usd-rate}")
    private BigDecimal inrToUsdRate;

    /**
     * Initiates an examination fee payment attempt.
     *
     * The original fee is retained in INR.
     * A USD amount is calculated and stored as a snapshot.
     */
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

        BigDecimal originalAmount = examFee.getTotalAmount();

        if (originalAmount == null
                || originalAmount.compareTo(BigDecimal.ZERO) <= 0) {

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

        validateExchangeRate();

        // Convert INR into USD using the configured exchange rate.
        // Example: 650 / 92 = 7.0652..., rounded to 7.07.
        BigDecimal gatewayAmount = originalAmount.divide(
                inrToUsdRate,
                2,
                RoundingMode.HALF_UP
        );

        if (gatewayAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalStateException(
                    "Converted PayPal amount must be greater than zero"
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
                // Original examination fee snapshot
                .amount(originalAmount)
                .originalCurrency(ORIGINAL_CURRENCY)
                // Exchange rate snapshot
                .exchangeRate(inrToUsdRate)
                // Converted PayPal amount snapshot
                .gatewayAmount(gatewayAmount)
                .gatewayCurrency(GATEWAY_CURRENCY)
                .paymentMethod(paymentMethod)
                .status(PaymentStatus.PENDING)
                .build();

        ExamPayment saved = examPaymentRepository.save(payment);

        return mapToResponse(saved);
    }

    /**
     * Validates the configured INR-to-USD exchange rate.
     */
    private void validateExchangeRate() {

        if (inrToUsdRate == null
                || inrToUsdRate.compareTo(BigDecimal.ZERO) <= 0) {

            throw new IllegalStateException(
                    "PayPal INR-to-USD exchange rate must be greater than zero"
            );
        }
    }

    /**
     * Returns payment history for the authenticated student.
     */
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

        validateStudentOwnership(
                examFee.getExaminationForm(),
                studentEmail
        );

        return examPaymentRepository
                .findByExamFeeOrderByInitiatedAtDesc(examFee)
                .stream()
                .map(this::mapToHistoryResponse)
                .toList();
    }

    /**
     * Ensures students can access only their own examination payments.
     */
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

    /**
     * Generates a unique internal transaction reference.
     */
    private String generateTransactionReference() {

        return "EXAMPAY-"
                + UUID.randomUUID().toString()
                .replace("-", "")
                .substring(0, 16)
                .toUpperCase();
    }

    /**
     * Maps payment information to the existing response DTO.
     *
     * The existing amount field continues to represent INR.
     */
    private ExamPaymentResponseDTO mapToResponse(ExamPayment payment) {

        ExamFee examFee = payment.getExamFee();

        return ExamPaymentResponseDTO.builder()
                .examPaymentId(payment.getExamPaymentId())
                .examFeeId(examFee.getExamFeeId())
                .examinationFormId(
                        examFee.getExaminationForm().getExaminationFormId()
                )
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

    /**
     * Maps payment information to the student's payment history.
     */
    private ExamPaymentHistoryResponseDTO mapToHistoryResponse(
            ExamPayment payment) {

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
