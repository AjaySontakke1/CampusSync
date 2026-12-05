package com.campussync.repository;

import com.campussync.entity.AcademicYear;
import com.campussync.entity.ClassTeacherAssignment;
import com.campussync.entity.Course;
import com.campussync.entity.Semester;
import com.campussync.entity.Teacher;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ClassTeacherAssignmentRepository
        extends JpaRepository<ClassTeacherAssignment, Long> {

    Optional<ClassTeacherAssignment>
    findByCourseAndSemesterAndAcademicYearAndDivisionAndActiveTrue(
            Course course,
            Semester semester,
            AcademicYear academicYear,
            String division
    );

    List<ClassTeacherAssignment> findByTeacherAndActiveTrue(Teacher teacher);

    List<ClassTeacherAssignment> findByActiveTrue();

    Optional<ClassTeacherAssignment>
    findByAssignmentIdAndActiveTrue(Long assignmentId);

    boolean existsByCourseAndSemesterAndAcademicYearAndDivisionAndActiveTrue(
            Course course,
            Semester semester,
            AcademicYear academicYear,
            String division
    );

    boolean existsByCourseAndSemesterAndAcademicYearAndDivisionAndActiveTrueAndAssignmentIdNot(
            Course course,
            Semester semester,
            AcademicYear academicYear,
            String division,
            Long assignmentId
    );
}
