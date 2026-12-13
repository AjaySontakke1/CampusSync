package com.campussync.repository;

import com.campussync.entity.ExamFee;
import com.campussync.entity.ExaminationForm;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ExamFeeRepository extends JpaRepository<ExamFee, Long> {

    Optional<ExamFee> findByExaminationForm(ExaminationForm examinationForm);

    Optional<ExamFee> findByExaminationForm_ExaminationFormId(Long examinationFormId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT ef FROM ExamFee ef WHERE ef.examinationForm.examinationFormId = :formId")
    Optional<ExamFee> findByExaminationFormIdForUpdate(@Param("formId") Long formId);

    boolean existsByExaminationForm(ExaminationForm examinationForm);
}
