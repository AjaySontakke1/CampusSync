package com.campussync.service;

import com.campussync.entity.*;
import com.campussync.enums.FeeInstallmentStatus;
import com.campussync.enums.FeeStatus;
import com.campussync.enums.PaymentStatus;
import com.campussync.exception.ResourceNotFoundException;
import com.campussync.repository.FeeInstallmentRepository;
import com.campussync.repository.FeeRepository;
import com.campussync.repository.PaymentRepository;
import com.campussync.repository.UserRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TuitionPaymentPersistenceService {

    private static final String DEFAULT_GATEWAY = "PAYPAL";

    private static final String ORIGINAL_CURRENCY = "INR";

    private static final String GATEWAY_CURRENCY = "USD";

    private final FeeInstallmentRepository feeInstallmentRepository;

    private final FeeRepository feeRepository;

    private final PaymentRepository paymentRepository;

    private final UserRepository userRepository;

    public record PendingPaymentResult(
            Payment payment,
            boolean createdNew
    ) {}

    @Transactional
    public PendingPaymentResult prepareOrGetPendingPayment(
            Long installmentId,
            String requesterEmail,
            BigDecimal requestedAmount,
            String paymentMethod,
            BigDecimal exchangeRate) {

        // 1. Lock the installment.
        FeeInstallment installment = feeInstallmentRepository
                .findByIdForUpdate(installmentId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Fee installment not found: " + installmentId
                ));

        Fee fee = installment.getFee();

        // 2. Verify student or linked-parent access.
        validateStudentOrParentAccess(
                fee.getStudent(),
                requesterEmail
        );

        // 3. Check whether installment is already paid.
        if (installment.getStatus() == FeeInstallmentStatus.PAID
                || paymentRepository.existsByInstallmentAndStatus(
                        installment,
                        PaymentStatus.SUCCESS)) {

            throw new IllegalStateException(
                    "This installment has already been paid"
            );
        }

        // 4. Reject partial-payment history.
        if (installment.getPaidAmount() != null
                && installment.getPaidAmount().compareTo(BigDecimal.ZERO) > 0) {

            throw new IllegalStateException(
                    "This installment has an existing partial payment. "
                    + "Please contact the college administration."
            );
        }

        BigDecimal payableAmount = installment.getAmount();

        if (payableAmount == null
                || payableAmount.compareTo(BigDecimal.ZERO) <= 0) {

            throw new IllegalStateException(
                    "Invalid installment amount"
            );
        }

        if (installment.getRemainingAmount() == null
                || installment.getRemainingAmount().compareTo(payableAmount) != 0) {

            throw new IllegalStateException(
                    "Installment balance does not match its original amount"
            );
        }

        // 5. Reject modified or partial payment amounts.
        if (requestedAmount != null
                && requestedAmount.compareTo(payableAmount) != 0) {

            throw new IllegalArgumentException(
                    "Full installment payment is required. Amount: "
                    + payableAmount
            );
        }

        // 6. Check for an existing pending payment.
        Payment existingPayment = paymentRepository
                .findFirstByInstallmentAndStatusOrderByPaymentDateDesc(
                        installment,
                        PaymentStatus.PENDING
                )
                .orElse(null);

        if (existingPayment != null) {
            return new PendingPaymentResult(existingPayment, false);
        }

        // 7. Validate exchange rate.
        if (exchangeRate == null
                || exchangeRate.compareTo(BigDecimal.ZERO) <= 0) {

            throw new IllegalStateException(
                    "Invalid PayPal exchange rate"
            );
        }

        // 8. Convert INR into USD.
        BigDecimal gatewayAmount = payableAmount.divide(
                exchangeRate,
                2,
                RoundingMode.HALF_UP
        );

        if (gatewayAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalStateException(
                    "Converted PayPal amount must be positive"
            );
        }

        // 9. Only PayPal is allowed in this online-payment flow.
        if (paymentMethod != null
                && !paymentMethod.isBlank()
                && !DEFAULT_GATEWAY.equalsIgnoreCase(paymentMethod.trim())) {

            throw new IllegalArgumentException(
                    "Only PayPal is supported for online tuition payments"
            );
        }

        User requester = userRepository.findByEmail(requesterEmail)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User not found"
                ));

        // 10. Create the internal payment record.
        Payment payment = Payment.builder()
                .fee(fee)
                .installment(installment)
                .amount(payableAmount)
                .transactionId(generateTransactionReference())
                .gatewayName(DEFAULT_GATEWAY)
                .originalCurrency(ORIGINAL_CURRENCY)
                .exchangeRate(exchangeRate)
                .gatewayAmount(gatewayAmount)
                .gatewayCurrency(GATEWAY_CURRENCY)
                .paymentMethod(DEFAULT_GATEWAY)
                .status(PaymentStatus.PENDING)
                .recordedBy(requester)
                .build();

        Payment savedPayment = paymentRepository.saveAndFlush(payment);

        return new PendingPaymentResult(savedPayment, true);
    }

    @Transactional
    public Payment updateGatewayOrder(
            Long paymentId,
            String gatewayOrderId) {

        Payment payment = paymentRepository.findByIdForUpdate(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Payment not found: " + paymentId
                ));

        if (gatewayOrderId == null || gatewayOrderId.isBlank()) {
            throw new IllegalArgumentException(
                    "PayPal order ID is required"
            );
        }

        if (payment.getGatewayOrderId() != null
                && !payment.getGatewayOrderId().equals(gatewayOrderId)) {

            throw new IllegalStateException(
                    "A different PayPal order is already linked to this payment"
            );
        }

        if (payment.getStatus() != PaymentStatus.PENDING) {
            throw new IllegalStateException(
                    "Only pending payments can receive a PayPal order"
            );
        }

        payment.setGatewayOrderId(gatewayOrderId);

        return paymentRepository.save(payment);
    }

    @Transactional
    public Payment getPaymentForCapture(
            String orderId,
            String requesterEmail) {

        Payment payment = paymentRepository
                .findByGatewayOrderIdForUpdate(orderId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Payment not found for PayPal order"
                ));

        validateStudentOrParentAccess(
                payment.getFee().getStudent(),
                requesterEmail
        );

        if (payment.getStatus() == PaymentStatus.FAILED
                || payment.getStatus() == PaymentStatus.REFUNDED) {
            throw new IllegalStateException(
                    "This payment cannot be captured"
            );
        }

        return payment;
    }

    @Transactional
    public Payment completePayment(
            Long paymentId,
            String orderId,
            String captureId,
            BigDecimal capturedAmount,
            String capturedCurrency) {

        if (captureId == null || captureId.isBlank()) {
            throw new IllegalStateException(
                    "Invalid PayPal capture ID"
            );
        }

        Payment payment = paymentRepository.findByIdForUpdate(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Payment not found"
                ));

        // Idempotency: never update balances twice.
        if (payment.getStatus() == PaymentStatus.SUCCESS) {

            if (captureId.equals(payment.getGatewayTransactionId())) {
                return payment;
            }

            throw new IllegalStateException(
                    "Payment already completed with another capture ID"
            );
        }

        if (payment.getStatus() != PaymentStatus.PENDING) {
            throw new IllegalStateException(
                    "Payment is not pending"
            );
        }

        if (orderId == null || !orderId.equals(payment.getGatewayOrderId())) {
            throw new IllegalStateException(
                    "PayPal order does not match payment"
            );
        }

        if (paymentRepository.existsByGatewayTransactionId(captureId)) {
            throw new IllegalStateException(
                    "This PayPal capture ID is already used"
            );
        }

        if (capturedAmount == null
                || capturedAmount.compareTo(payment.getGatewayAmount()) != 0) {
            throw new IllegalStateException(
                    "Captured amount does not match payment amount"
            );
        }

        if (capturedCurrency == null
                || !payment.getGatewayCurrency().equalsIgnoreCase(capturedCurrency)) {
            throw new IllegalStateException(
                    "Captured currency does not match payment currency"
            );
        }

        FeeInstallment installment = feeInstallmentRepository
                .findByIdForUpdate(
                        payment.getInstallment().getInstallmentId()
                )
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Installment not found"
                ));

        Fee fee = feeRepository.findByIdForUpdate(
                payment.getFee().getFeeId()
        ).orElseThrow(() -> new ResourceNotFoundException(
                "Fee not found"
        ));

        // Verify installment is still payable.
        if (installment.getStatus() == FeeInstallmentStatus.PAID
                || installment.getRemainingAmount()
                        .compareTo(payment.getAmount()) != 0) {

            throw new IllegalStateException(
                    "Installment balance has changed. Administration review required."
            );
        }

        // Update installment.
        installment.setPaidAmount(payment.getAmount());
        installment.setRemainingAmount(BigDecimal.ZERO);
        installment.setStatus(FeeInstallmentStatus.PAID);

        // Update parent fee.
        BigDecimal newPaidAmount = fee.getPaidAmount()
                .add(payment.getAmount());

        BigDecimal newRemainingAmount = fee.getTotalAmount()
                .subtract(newPaidAmount);

        if (newRemainingAmount.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalStateException(
                    "Payment exceeds the fee balance"
            );
        }

        fee.setPaidAmount(newPaidAmount);
        fee.setRemainingAmount(newRemainingAmount);

        fee.setStatus(
                newRemainingAmount.compareTo(BigDecimal.ZERO) == 0
                        ? FeeStatus.PAID
                        : FeeStatus.PARTIALLY_PAID
        );

        // Update payment.
        payment.setGatewayTransactionId(captureId);
        payment.setStatus(PaymentStatus.SUCCESS);
        payment.setCompletedAt(LocalDateTime.now());
        payment.setFailureReason(null);

        if (payment.getReceiptNumber() == null) {
            payment.setReceiptNumber(
                    "CS-TUITION-" + payment.getPaymentId()
                            + "-" + System.currentTimeMillis()
            );
        }

        feeInstallmentRepository.save(installment);
        feeRepository.save(fee);

        return paymentRepository.save(payment);
    }

    @Transactional
    public Payment markPaymentFailed(
            Long paymentId,
            String failureReason) {

        Payment payment = paymentRepository.findByIdForUpdate(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Payment not found: " + paymentId
                ));

        if (payment.getStatus() == PaymentStatus.SUCCESS) {
            throw new IllegalStateException(
                    "Successful payment cannot be marked as failed"
            );
        }

        payment.setStatus(PaymentStatus.FAILED);
        payment.setFailureReason(truncateFailureReason(failureReason));

        return paymentRepository.save(payment);
    }

    private void validateStudentOrParentAccess(
            Student student,
            String requesterEmail) {

        if (student == null
                || requesterEmail == null
                || requesterEmail.isBlank()) {

            throw new AccessDeniedException(
                    "You are not authorized to pay this installment"
            );
        }

        boolean isStudentOwner = student.getUser() != null
                && requesterEmail.equalsIgnoreCase(
                        student.getUser().getEmail()
                );

        boolean isLinkedParent = student.getParent() != null
                && student.getParent().getUser() != null
                && requesterEmail.equalsIgnoreCase(
                        student.getParent().getUser().getEmail()
                );

        if (!isStudentOwner && !isLinkedParent) {
            throw new AccessDeniedException(
                    "You can only pay your own or your linked child's fees"
            );
        }
    }

    private String generateTransactionReference() {
        return "TUITIONPAY-"
                + UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 16)
                .toUpperCase();
    }

    private String truncateFailureReason(String reason) {

        if (reason == null || reason.isBlank()) {
            return "Unable to process PayPal payment";
        }

        return reason.length() > 500
                ? reason.substring(0, 500)
                : reason;
    }
}
