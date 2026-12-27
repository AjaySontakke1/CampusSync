package com.campussync.repository;

import com.campussync.entity.Fee;
import com.campussync.entity.FeeStructure;
import com.campussync.entity.Student;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FeeRepository extends JpaRepository<Fee, Long> {

    List<Fee> findByStudent(Student student);

    // Prevent duplicate fee generation
    boolean existsByStudentAndFeeStructure(
            Student student,
            FeeStructure feeStructure
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT f FROM Fee f WHERE f.feeId = :feeId")
    Optional<Fee> findByIdForUpdate(@Param("feeId") Long feeId);
}
