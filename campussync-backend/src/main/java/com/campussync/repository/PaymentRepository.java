package com.campussync.repository;

import com.campussync.entity.Fee;
import com.campussync.entity.FeeInstallment;
import com.campussync.entity.Payment;
import com.campussync.enums.PaymentStatus;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {

    List<Payment> findByFeeOrderByPaymentDateDesc(Fee fee);

    List<Payment> findByInstallmentOrderByPaymentDateDesc(
            FeeInstallment installment
    );

    List<Payment> findByFeeAndStatusOrderByPaymentDateDesc(
            Fee fee,
            PaymentStatus status
    );

    Optional<Payment> findByTransactionId(String transactionId);

    boolean existsByTransactionId(String transactionId);

    Optional<Payment> findByReceiptNumber(String receiptNumber);

    Optional<Payment> findByGatewayTransactionId(String gatewayTransactionId);

    boolean existsByGatewayTransactionId(String gatewayTransactionId);

    boolean existsByInstallmentAndStatus(
            FeeInstallment installment,
            PaymentStatus status
    );

    @EntityGraph(attributePaths = {
            "fee",
            "fee.student",
            "fee.student.user",
            "installment"
    })
    Optional<Payment> findFirstByInstallmentAndStatusOrderByPaymentDateDesc(
            FeeInstallment installment,
            PaymentStatus status
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @EntityGraph(attributePaths = {
            "fee",
            "fee.student",
            "fee.student.user",
            "installment"
    })
    @Query("SELECT p FROM Payment p WHERE p.paymentId = :paymentId")
    Optional<Payment> findByIdForUpdate(
            @Param("paymentId") Long paymentId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @EntityGraph(attributePaths = {
            "fee",
            "fee.student",
            "fee.student.user",
            "fee.student.parent",
            "fee.student.parent.user",
            "installment"
    })
    @Query("SELECT p FROM Payment p WHERE p.gatewayOrderId = :orderId")
    Optional<Payment> findByGatewayOrderIdForUpdate(
            @Param("orderId") String orderId
    );

    // Student payment history
    @EntityGraph(attributePaths = {
            "fee",
            "fee.student",
            "fee.student.user",
            "fee.course",
            "fee.semester",
            "installment"
    })
    List<Payment> findByFee_Student_StudentIdOrderByPaymentDateDesc(
            Long studentId
    );

    // Specific payment belonging to a student
    @EntityGraph(attributePaths = {
            "fee",
            "fee.student",
            "fee.student.user",
            "fee.course",
            "fee.semester",
            "installment"
    })
    Optional<Payment> findByPaymentIdAndFee_Student_StudentId(
            Long paymentId,
            Long studentId
    );

    // Parent payment history for a linked child
    @EntityGraph(attributePaths = {
            "fee",
            "fee.student",
            "fee.student.user",
            "fee.student.parent",
            "fee.student.parent.user",
            "fee.course",
            "fee.semester",
            "installment"
    })
    List<Payment> findByFee_Student_StudentIdAndFee_Student_Parent_User_EmailOrderByPaymentDateDesc(
            Long studentId,
            String parentEmail
    );

    // Specific payment belonging to a linked child
    @EntityGraph(attributePaths = {
            "fee",
            "fee.student",
            "fee.student.user",
            "fee.student.parent",
            "fee.student.parent.user",
            "fee.course",
            "fee.semester",
            "installment"
    })
    Optional<Payment> findByPaymentIdAndFee_Student_StudentIdAndFee_Student_Parent_User_Email(
            Long paymentId,
            Long studentId,
            String parentEmail
    );
}
