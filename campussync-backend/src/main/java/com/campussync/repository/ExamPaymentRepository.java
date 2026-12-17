package com.campussync.repository;

import com.campussync.entity.ExamFee;
import com.campussync.entity.ExamPayment;
import com.campussync.enums.PaymentStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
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

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @EntityGraph(attributePaths = {
            "examFee",
            "examFee.examinationForm",
            "examFee.examinationForm.student",
            "examFee.examinationForm.student.user"
    })
    Optional<ExamPayment> findByGatewayOrderId(String gatewayOrderId);
}
