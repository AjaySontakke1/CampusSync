package com.campussync.repository;

import com.campussync.entity.ExaminationSession;
import com.campussync.entity.HallTicket;
import com.campussync.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface HallTicketRepository
        extends JpaRepository<HallTicket, Long> {

    boolean existsByStudentAndExaminationSession(
            Student student,
            ExaminationSession examinationSession
    );

    Optional<HallTicket> findByStudentAndExaminationSession(
            Student student,
            ExaminationSession examinationSession
    );

    List<HallTicket> findByExaminationSession(
            ExaminationSession examinationSession
    );

    Optional<HallTicket> findByHallTicketNumber(
            String hallTicketNumber
    );
}
