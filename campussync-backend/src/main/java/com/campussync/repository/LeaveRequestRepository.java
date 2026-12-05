package com.campussync.repository;

import com.campussync.entity.LeaveRequest;
import com.campussync.entity.Student;
import com.campussync.enums.LeaveStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long> {

    List<LeaveRequest> findByStudentOrderByAppliedAtDesc(Student student);

    List<LeaveRequest> findByStudentAndStatusOrderByAppliedAtDesc(
            Student student,
            LeaveStatus status
    );

    Optional<LeaveRequest> findByLeaveRequestIdAndStatus(
            Long leaveRequestId,
            LeaveStatus status
    );

    List<LeaveRequest> findByStudentInAndStatusOrderByAppliedAtDesc(
            List<Student> students,
            LeaveStatus status
    );
}

