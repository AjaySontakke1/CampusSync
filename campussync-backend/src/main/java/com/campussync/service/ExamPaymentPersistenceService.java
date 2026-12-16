package com.campussync.service;

import com.campussync.entity.ExamPayment;
import com.campussync.enums.PaymentStatus;
import com.campussync.exception.ResourceNotFoundException;
import com.campussync.repository.ExamPaymentRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ExamPaymentPersistenceService {

    private final ExamPaymentRepository examPaymentRepository;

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

    private String truncateFailureReason(String reason) {

        if (reason == null || reason.isBlank()) {
            return "Unable to create PayPal order";
        }

        return reason.length() > 500
                ? reason.substring(0, 500)
                : reason;
    }
}
