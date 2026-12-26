package com.campussync.repository;

import com.campussync.entity.ExamResult;
import com.campussync.entity.ExamResultCorrectionHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ExamResultCorrectionHistoryRepository
        extends JpaRepository<ExamResultCorrectionHistory, Long> {

    List<ExamResultCorrectionHistory> findByExamResultOrderByCorrectedAtDesc(
            ExamResult examResult
    );
}
