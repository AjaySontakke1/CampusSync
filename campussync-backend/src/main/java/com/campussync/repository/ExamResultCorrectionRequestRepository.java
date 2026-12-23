package com.campussync.repository;

import com.campussync.entity.ExamResult;
import com.campussync.entity.ExamResultCorrectionRequest;
import com.campussync.entity.Student;
import com.campussync.enums.ResultCorrectionRequestStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ExamResultCorrectionRequestRepository
        extends JpaRepository<ExamResultCorrectionRequest, Long> {

    List<ExamResultCorrectionRequest> findByStudent(Student student);

    List<ExamResultCorrectionRequest> findByExamResult(ExamResult examResult);

    List<ExamResultCorrectionRequest> findByStatus(
            ResultCorrectionRequestStatus status
    );

    List<ExamResultCorrectionRequest> findAllByOrderByCreatedAtDesc();

    List<ExamResultCorrectionRequest> findByStatusOrderByCreatedAtDesc(
            ResultCorrectionRequestStatus status
    );

    List<ExamResultCorrectionRequest> findByStatusOrderByCreatedAtAsc(
            ResultCorrectionRequestStatus status
    );

    List<ExamResultCorrectionRequest> findByStatusInOrderByCreatedAtAsc(
            List<ResultCorrectionRequestStatus> statuses
    );

    Optional<ExamResultCorrectionRequest> findByRequestNumber(
            String requestNumber
    );

    boolean existsByPhysicalApplicationNumber(
            String physicalApplicationNumber
    );
}
