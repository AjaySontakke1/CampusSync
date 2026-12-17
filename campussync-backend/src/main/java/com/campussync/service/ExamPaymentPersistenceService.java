package com.campussync.service;

import com.campussync.entity.ExamFee;
import com.campussync.entity.ExamPayment;
import com.campussync.enums.ExamFeeStatus;
import com.campussync.enums.PaymentStatus;
import com.campussync.exception.ResourceNotFoundException;
import com.campussync.repository.ExamFeeRepository;
import com.campussync.repository.ExamPaymentRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class ExamPaymentPersistenceService {

    private final ExamPaymentRepository examPaymentRepository;

    private final ExamFeeRepository examFeeRepository;

    /**
     * Transaction 1:
     * Saves a new payment attempt in the database.
     *
     * The transaction commits when this method successfully returns.
     */
    @Transactional
    public ExamPayment savePendingPayment(ExamPayment payment) {

        return examPaymentRepository.saveAndFlush(payment);
    }

    /**
     * Transaction 2:
     * Saves the PayPal order ID after PayPal successfully
     * creates an order.
     */
    @Transactional
    public ExamPayment updateGatewayOrder(
            Long paymentId,
            String gatewayOrderId) {

        ExamPayment payment = examPaymentRepository.findById(paymentId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Exam payment not found: " + paymentId
                        )
                );

        payment.setGatewayOrderId(gatewayOrderId);

        return examPaymentRepository.save(payment);
    }

    /**
     * Transaction 3:
     * Marks a payment attempt as FAILED only when PayPal
     * definitively rejects order creation.
     */
    @Transactional
    public ExamPayment markPaymentFailed(
            Long paymentId,
            String failureReason) {

        ExamPayment payment = examPaymentRepository.findById(paymentId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Exam payment not found: " + paymentId
                        )
                );

        if (payment.getStatus() == PaymentStatus.SUCCESS) {
            throw new IllegalStateException(
                    "Successful payment cannot be marked as failed"
            );
        }

        payment.setStatus(PaymentStatus.FAILED);
        payment.setFailureReason(truncateFailureReason(failureReason));

        return examPaymentRepository.save(payment);
    }

    /**
     * Marks one examination payment as successful
     * and only its associated examination fee as paid.
     */
    @Transactional
    public ExamPayment markPaymentSuccessful(
            Long paymentId,
            String captureId) {

        if (captureId == null || captureId.isBlank()) {
            throw new IllegalArgumentException(
                    "PayPal capture ID cannot be empty"
            );
        }

        ExamPayment payment = examPaymentRepository.findById(paymentId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Exam payment not found: " + paymentId
                        )
                );

        // Handle repeated requests safely.
        if (payment.getStatus() == PaymentStatus.SUCCESS) {

            if (captureId.equals(payment.getGatewayTransactionId())) {
                return payment;
            }

            throw new IllegalStateException(
                    "Payment was already completed with a different capture ID"
            );
        }

        if (payment.getStatus() != PaymentStatus.PENDING) {
            throw new IllegalStateException(
                    "Only pending payments can be marked as successful"
            );
        }

        if (payment.getGatewayOrderId() == null
                || payment.getGatewayOrderId().isBlank()) {
            throw new IllegalStateException(
                    "PayPal order ID is missing"
            );
        }

        ExamFee examFee = payment.getExamFee();

        if (examFee.getStatus() == ExamFeeStatus.PAID) {
            throw new IllegalStateException(
                    "Examination fee has already been paid"
            );
        }

        LocalDateTime now = LocalDateTime.now();

        // Update only this payment attempt.
        payment.setGatewayTransactionId(captureId);
        payment.setStatus(PaymentStatus.SUCCESS);
        payment.setCompletedAt(now);
        payment.setFailureReason(null);

        // Update only the fee linked to this payment.
        examFee.setStatus(ExamFeeStatus.PAID);
        examFee.setPaidAt(now);

        examFeeRepository.save(examFee);

        return examPaymentRepository.save(payment);
    }

    private String truncateFailureReason(String reason) {

        if (reason == null || reason.isBlank()) {
            return "Unable to create PayPal order";
        }

        return reason.length() > 500
                ? reason.substring(0, 500)
                : reason;
    }
}
