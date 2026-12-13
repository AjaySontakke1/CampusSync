package com.campussync.repository;

import com.campussync.entity.ExamFee;
import com.campussync.entity.ExaminationForm;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ExamFeeRepository extends JpaRepository<ExamFee, Long> {

    Optional<ExamFee> findByExaminationForm(ExaminationForm examinationForm);

    Optional<ExamFee> findByExaminationForm_ExaminationFormId(Long examinationFormId);

    boolean existsByExaminationForm(ExaminationForm examinationForm);
}
