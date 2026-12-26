package com.campussync.service;

import com.campussync.entity.Fee;
import com.campussync.entity.FeeInstallment;
import com.campussync.enums.FeeInstallmentStatus;
import com.campussync.repository.FeeInstallmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

/**
 * Generates and manages the fixed two-installment schedule for student fees.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class FeeInstallmentService {

    private static final BigDecimal TWO = new BigDecimal("2");

    private final FeeInstallmentRepository installmentRepository;

    /**
     * Generates two 50/50 installments using today's date (capped at final due date)
     * for installment 1 and {@code fee.getDueDate()} for installment 2.
     */
    public List<FeeInstallment> generateInstallmentsForFee(Fee fee) {
        if (fee == null || fee.getDueDate() == null) {
            throw new IllegalArgumentException(
                    "Fee and final due date are required to generate installments");
        }

        LocalDate today = LocalDate.now();
        LocalDate defaultFirstDueDate = today.isAfter(fee.getDueDate())
                ? fee.getDueDate()
                : today;

        return generateInstallmentsForFee(fee, defaultFirstDueDate);
    }

    /**
     * Generates two 50/50 installments for a fee using an explicit first-installment due date.
     */
    public List<FeeInstallment> generateInstallmentsForFee(
            Fee fee,
            LocalDate firstInstallmentDueDate) {

        if (fee == null || fee.getTotalAmount() == null || fee.getDueDate() == null) {
            throw new IllegalArgumentException(
                    "Fee, total amount, and due date are required");
        }

        if (fee.getTotalAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "Fee total amount must be positive to generate installments");
        }

        if (firstInstallmentDueDate == null) {
            throw new IllegalArgumentException("First installment due date is required");
        }

        if (firstInstallmentDueDate.isAfter(fee.getDueDate())) {
            throw new IllegalArgumentException(
                    "First installment due date cannot be after the final fee due date");
        }

        if (installmentRepository.existsByFee(fee)) {
            throw new IllegalStateException(
                    "Installments have already been generated for this fee");
        }

        BigDecimal total = fee.getTotalAmount();
        BigDecimal firstAmount = total.divide(TWO, 2, RoundingMode.HALF_UP);
        BigDecimal secondAmount = total.subtract(firstAmount);

        FeeInstallment firstInstallment = FeeInstallment.builder()
                .fee(fee)
                .installmentNumber(1)
                .amount(firstAmount)
                .paidAmount(BigDecimal.ZERO)
                .remainingAmount(firstAmount)
                .dueDate(firstInstallmentDueDate)
                .status(FeeInstallmentStatus.PENDING)
                .build();

        FeeInstallment secondInstallment = FeeInstallment.builder()
                .fee(fee)
                .installmentNumber(2)
                .amount(secondAmount)
                .paidAmount(BigDecimal.ZERO)
                .remainingAmount(secondAmount)
                .dueDate(fee.getDueDate())
                .status(FeeInstallmentStatus.PENDING)
                .build();

        return installmentRepository.saveAll(List.of(firstInstallment, secondInstallment));
    }
}
