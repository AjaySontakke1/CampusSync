package com.campussync.repository;

import com.campussync.entity.ExamFee;
import com.campussync.entity.ExamPayment;
import com.campussync.enums.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ExamPaymentRepository extends JpaRepository<ExamPayment, Long> {

    List<ExamPayment> findByExamFeeOrderByInitiatedAtDesc(ExamFee examFee);

    boolean existsByExamFeeAndStatus(ExamFee examFee, PaymentStatus status);

    Optional<ExamPayment> findFirstByExamFeeAndStatusOrderByInitiatedAtDesc(
            ExamFee examFee,
            PaymentStatus status
    );

    Optional<ExamPayment> findByTransactionReference(String transactionReference);

    Optional<ExamPayment> findByGatewayOrderId(String gatewayOrderId);
}
