package com.campussync.repository;

import com.campussync.entity.Fee;
import com.campussync.entity.FeeInstallment;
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
public interface FeeInstallmentRepository
        extends JpaRepository<FeeInstallment, Long> {

    List<FeeInstallment> findByFeeOrderByInstallmentNumberAsc(Fee fee);

    boolean existsByFee(Fee fee);

    Optional<FeeInstallment> findByFeeAndInstallmentNumber(
            Fee fee,
            Integer installmentNumber
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @EntityGraph(attributePaths = {
            "fee",
            "fee.course",
            "fee.semester",
            "fee.student",
            "fee.student.user",
            "fee.student.parent",
            "fee.student.parent.user"
    })
    @Query("SELECT fi FROM FeeInstallment fi WHERE fi.installmentId = :installmentId")
    Optional<FeeInstallment> findByIdForUpdate(
            @Param("installmentId") Long installmentId
    );
}
