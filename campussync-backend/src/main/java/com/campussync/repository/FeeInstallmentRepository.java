package com.campussync.repository;

import com.campussync.entity.Fee;
import com.campussync.entity.FeeInstallment;
import org.springframework.data.jpa.repository.JpaRepository;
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
}
