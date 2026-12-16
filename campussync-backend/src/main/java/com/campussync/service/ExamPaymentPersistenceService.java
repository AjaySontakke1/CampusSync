package com.campussync.service;

import com.campussync.entity.ExamPayment;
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
}
