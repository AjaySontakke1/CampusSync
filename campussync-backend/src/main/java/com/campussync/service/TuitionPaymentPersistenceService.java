package com.campussync.service;

import com.campussync.entity.*;
import com.campussync.enums.FeeInstallmentStatus;
import com.campussync.enums.PaymentStatus;
import com.campussync.exception.ResourceNotFoundException;
import com.campussync.repository.FeeInstallmentRepository;
import com.campussync.repository.PaymentRepository;
import com.campussync.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TuitionPaymentPersistenceService {

    private static final String DEFAULT_GATEWAY = "PAYPAL";
    private static final String ORIGINAL_CURRENCY = "INR";
    private static final String GATEWAY_CURRENCY = "USD";

    private final FeeInstallmentRepository feeInstallmentRepository;
    private final PaymentRepository paymentRepository;
    private final UserRepository userRepository;

    public record PendingPaymentResult(Payment payment, boolean createdNew) {
    }

    /**
     * Acquires a PESSIMISTIC_WRITE lock on the target installment, validates
     * authorization and full-installment rules, and either reuses an active
     * PENDING payment or creates one new PENDING payment record.
     */
    @Transactional
    public PendingPaymentResult prepareOrGetPendingPayment(
            Long installmentId,
            String requesterEmail,
            BigDecimal requestedAmount,
            String paymentMethod,
            BigDecimal exchangeRate) {

        FeeInstallment installment = feeInstallmentRepository
                .findByIdForUpdate(installmentId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Fee installment not found with id: " + installmentId));

        Fee fee = installment.getFee();
        validateStudentOrParentAccess(fee.getStudent(), requesterEmail);

        if (installment.getStatus() == FeeInstallmentStatus.PAID
                || paymentRepository.existsByInstallmentAndStatus(
                        installment, PaymentStatus.SUCCESS)) {
            throw new IllegalStateException(
                    "Installment " + installment.getInstallmentNumber() + " has already been paid");
        }

        BigDecimal payableAmount = installment.getRemainingAmount();
        if (payableAmount == null || payableAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalStateException("No payable amount remaining for this installment");
        }

        if (requestedAmount != null && requestedAmount.compareTo(payableAmount) != 0) {
            throw new IllegalArgumentException(
                    "Partial or modified installment payment is not allowed. Exact required amount is: "
                            + payableAmount);
        }

        Payment existingPending = paymentRepository
                .findFirstByInstallmentAndStatusOrderByPaymentDateDesc(
                        installment, PaymentStatus.PENDING)
                .orElse(null);

        if (existingPending != null) {
            return new PendingPaymentResult(existingPending, false);
        }

        if (exchangeRate == null || exchangeRate.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalStateException(
                    "PayPal INR-to-USD exchange rate must be greater than zero");
        }

        BigDecimal gatewayAmount = payableAmount.divide(exchangeRate, 2, RoundingMode.HALF_UP);
        if (gatewayAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalStateException("Converted PayPal amount must be greater than zero");
        }

        User requester = userRepository.findByEmail(requesterEmail)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User not found with email: " + requesterEmail));

        String resolvedMethod = (paymentMethod != null && !paymentMethod.isBlank())
                ? paymentMethod.trim().toUpperCase()
                : DEFAULT_GATEWAY;

        Payment newPayment = Payment.builder()
                .fee(fee)
                .installment(installment)
                .amount(payableAmount)
                .transactionId(generateTransactionReference())
                .gatewayName(DEFAULT_GATEWAY)
                .originalCurrency(ORIGINAL_CURRENCY)
                .exchangeRate(exchangeRate)
                .gatewayAmount(gatewayAmount)
                .gatewayCurrency(GATEWAY_CURRENCY)
                .paymentMethod(resolvedMethod)
                .status(PaymentStatus.PENDING)
                .recordedBy(requester)
                .build();

        Payment savedPayment = paymentRepository.saveAndFlush(newPayment);
        return new PendingPaymentResult(savedPayment, true);
    }

    @Transactional
    public Payment updateGatewayOrder(Long paymentId, String gatewayOrderId) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Payment not found with id: " + paymentId));

        payment.setGatewayOrderId(gatewayOrderId);
        return paymentRepository.save(payment);
    }

    @Transactional
    public Payment markPaymentFailed(Long paymentId, String failureReason) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Payment not found with id: " + paymentId));

        if (payment.getStatus() == PaymentStatus.SUCCESS) {
            throw new IllegalStateException("Successful payment cannot be marked as failed");
        }

        payment.setStatus(PaymentStatus.FAILED);
        payment.setFailureReason(truncateFailureReason(failureReason));
        return paymentRepository.save(payment);
    }

    private void validateStudentOrParentAccess(Student student, String requesterEmail) {
        if (student == null || requesterEmail == null || requesterEmail.isBlank()) {
            throw new AccessDeniedException("You are not authorized to pay this installment");
        }

        boolean isStudentOwner = student.getUser() != null
                && requesterEmail.equalsIgnoreCase(student.getUser().getEmail());

        boolean isLinkedParent = student.getParent() != null
                && student.getParent().getUser() != null
                && requesterEmail.equalsIgnoreCase(student.getParent().getUser().getEmail());

        if (!isStudentOwner && !isLinkedParent) {
            throw new AccessDeniedException(
                    "You can only initiate fee payments for yourself or your linked child");
        }
    }

    private String generateTransactionReference() {
        return "TUITIONPAY-"
                + UUID.randomUUID().toString()
                .replace("-", "")
                .substring(0, 16)
                .toUpperCase();
    }

    private String truncateFailureReason(String reason) {
        if (reason == null || reason.isBlank()) {
            return "Unable to process PayPal order";
        }
        return reason.length() > 500 ? reason.substring(0, 500) : reason;
    }
}
