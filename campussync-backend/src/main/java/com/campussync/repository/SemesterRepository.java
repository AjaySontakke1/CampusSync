package com.campussync.repository;

import com.campussync.entity.Course;
import com.campussync.entity.Semester;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface SemesterRepository extends JpaRepository<Semester, Long> {

    Optional<Semester> findBySemesterIdAndCourse(Long semesterId, Course course);
}
