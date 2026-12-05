package com.campussync.repository;

import com.campussync.entity.Department;
import com.campussync.entity.Teacher;
import com.campussync.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TeacherRepository extends JpaRepository<Teacher, Long> {

    Optional<Teacher> findByUser(User user);

    Optional<Teacher> findByUserEmail(String email);

    boolean existsByDepartment(Department department);

    boolean existsByEmployeeId(String employeeId);

    boolean existsByEmployeeIdAndTeacherIdNot(String employeeId, Long teacherId);
}

