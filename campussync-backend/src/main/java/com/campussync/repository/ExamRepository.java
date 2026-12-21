package com.campussync.repository;

import com.campussync.entity.AcademicYear;
import com.campussync.entity.Course;
import com.campussync.entity.Exam;
import com.campussync.entity.ExaminationSession;
import com.campussync.entity.Semester;
import com.campussync.entity.Subject;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface ExamRepository extends JpaRepository<Exam, Long> {

    List<Exam> findByActiveTrue();

    Optional<Exam> findByExamIdAndActiveTrue(Long examId);

    List<Exam> findByCourseAndSemesterAndAcademicYearAndDivisionAndActiveTrue(
            Course course,
            Semester semester,
            AcademicYear academicYear,
            String division
    );

    List<Exam> findByCourseAndSemesterAndDivisionAndActiveTrue(
            Course course,
            Semester semester,
            String division
    );

    boolean existsBySubjectAndExamDateAndStartTimeAndActiveTrue(
            Subject subject,
            LocalDate examDate,
            LocalTime startTime
    );

    List<Exam> findByExaminationSessionAndActiveTrue(
            ExaminationSession examinationSession
    );

    List<Exam> findByExamDateAndActiveTrue(LocalDate examDate);
}
