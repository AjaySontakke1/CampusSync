package com.campussync.repository;

import com.campussync.entity.ExamFeeStructure;
import com.campussync.entity.ExaminationSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ExamFeeStructureRepository
        extends JpaRepository<ExamFeeStructure, Long> {

    Optional<ExamFeeStructure> findByExaminationSession(
            ExaminationSession examinationSession
    );

    Optional<ExamFeeStructure> findByExaminationSessionAndActiveTrue(
            ExaminationSession examinationSession
    );

    Optional<ExamFeeStructure> findByExaminationSession_ExaminationSessionIdAndActiveTrue(
            Long examinationSessionId
    );

    boolean existsByExaminationSessionAndActiveTrue(
            ExaminationSession examinationSession
    );
}
