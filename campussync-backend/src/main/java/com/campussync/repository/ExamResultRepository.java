package com.campussync.repository;

import com.campussync.entity.Exam;
import com.campussync.entity.ExamResult;
import com.campussync.entity.Student;
import com.campussync.enums.ResultWorkflowStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ExamResultRepository extends JpaRepository<ExamResult, Long> {

    List<ExamResult> findByStudent(Student student);

    List<ExamResult> findByStudentAndPublishedTrue(Student student);

    boolean existsByExamAndStudent(
            Exam exam,
            Student student
    );

    List<ExamResult> findByExam(Exam exam);

    List<ExamResult> findByExamAndWorkflowStatus(
            Exam exam,
            ResultWorkflowStatus workflowStatus
    );

    Optional<ExamResult> findByResultIdAndExam(
            Long resultId,
            Exam exam
    );

    List<ExamResult> findByWorkflowStatusOrderBySubmittedAtAsc(
            ResultWorkflowStatus workflowStatus
    );

    List<ExamResult> findByExamAndWorkflowStatusOrderBySubmittedAtAsc(
            Exam exam,
            ResultWorkflowStatus workflowStatus
    );

    Optional<ExamResult> findByResultIdAndWorkflowStatus(
            Long resultId,
            ResultWorkflowStatus workflowStatus
    );
}
