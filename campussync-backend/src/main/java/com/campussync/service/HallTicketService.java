package com.campussync.service;

import com.campussync.dto.response.ExamScheduleResponseDTO;
import com.campussync.dto.response.HallTicketResponseDTO;
import com.campussync.entity.Exam;
import com.campussync.entity.ExaminationForm;
import com.campussync.entity.ExaminationFormSubject;
import com.campussync.entity.ExaminationSession;
import com.campussync.entity.HallTicket;
import com.campussync.entity.Student;
import com.campussync.enums.ExaminationFormStatus;
import com.campussync.enums.HallTicketStatus;
import com.campussync.exception.ResourceNotFoundException;
import com.campussync.repository.ExamRepository;
import com.campussync.repository.ExaminationFormRepository;
import com.campussync.repository.ExaminationFormSubjectRepository;
import com.campussync.repository.HallTicketRepository;
import com.campussync.repository.StudentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Generates session-level hall tickets for approved student examination forms
 * after verifying scheduled papers and preventing duplicate issuance.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class HallTicketService {

    private final HallTicketRepository hallTicketRepository;
    private final ExaminationFormRepository formRepository;
    private final ExaminationFormSubjectRepository formSubjectRepository;
    private final StudentRepository studentRepository;
    private final ExamRepository examRepository;
    private final ExaminationScheduleService examinationScheduleService;

    /**
     * Generates a {@link HallTicketStatus#GENERATED} hall ticket for an approved examination form.
     */
    public HallTicketResponseDTO generateHallTicket(
            Long studentId,
            Long sessionId) {

        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));

        if (student.getDivision() == null || student.getDivision().isBlank()) {
            throw new IllegalArgumentException("Student division is not assigned");
        }

        ExaminationForm form = formRepository
                .findByStudentAndExaminationSession_ExaminationSessionId(student, sessionId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Examination form not found"));

        if (form.getStatus() != ExaminationFormStatus.APPROVED) {
            throw new IllegalStateException(
                    "Hall ticket can only be generated for approved forms");
        }

        ExaminationSession session = form.getExaminationSession();

        if (hallTicketRepository.existsByStudentAndExaminationSession(student, session)) {
            throw new IllegalStateException(
                    "Hall ticket already generated for this examination session");
        }

        List<ExaminationFormSubject> formSubjects =
                formSubjectRepository.findByExaminationFormOrderBySubjectSubjectNameAsc(form);

        if (formSubjects.isEmpty()) {
            throw new IllegalStateException(
                    "No examination subjects found for this student");
        }

        Set<Long> registeredSubjectIds = formSubjects.stream()
                .map(formSubject -> formSubject.getSubject().getSubjectId())
                .collect(Collectors.toSet());

        String normalizedDivision = student.getDivision().trim();

        List<Exam> studentExams = examRepository
                .findByExaminationSessionAndActiveTrue(session)
                .stream()
                .filter(exam -> registeredSubjectIds.contains(exam.getSubject().getSubjectId()))
                .filter(exam -> Objects.equals(
                        exam.getCourse().getCourseId(),
                        student.getCourse().getCourseId()))
                .filter(exam -> exam.getDivision().equalsIgnoreCase(normalizedDivision))
                .sorted(Comparator.comparing(Exam::getExamDate)
                        .thenComparing(Exam::getStartTime))
                .toList();

        Set<Long> scheduledSubjectIds = studentExams.stream()
                .map(exam -> exam.getSubject().getSubjectId())
                .collect(Collectors.toSet());

        boolean missingSchedule = registeredSubjectIds.stream()
                .anyMatch(subjectId -> !scheduledSubjectIds.contains(subjectId));

        if (missingSchedule) {
            throw new IllegalStateException(
                    "Examination schedules are missing for one or more registered subjects");
        }

        HallTicket hallTicket = HallTicket.builder()
                .student(student)
                .examinationSession(session)
                .hallTicketNumber(generateUniqueTicketNumber())
                .status(HallTicketStatus.GENERATED)
                .generatedAt(LocalDateTime.now())
                .build();

        hallTicket = hallTicketRepository.save(hallTicket);

        return mapToResponse(hallTicket, studentExams);
    }

    private String generateUniqueTicketNumber() {

        String ticketNumber;

        do {
            ticketNumber = "HT-" + UUID.randomUUID()
                    .toString()
                    .substring(0, 8)
                    .toUpperCase();
        } while (hallTicketRepository.findByHallTicketNumber(ticketNumber).isPresent());

        return ticketNumber;
    }

    private HallTicketResponseDTO mapToResponse(
            HallTicket hallTicket,
            List<Exam> exams) {

        Student student = hallTicket.getStudent();

        List<ExamScheduleResponseDTO> examinationDetails = exams.stream()
                .map(examinationScheduleService::toResponse)
                .toList();

        return HallTicketResponseDTO.builder()
                .hallTicketId(hallTicket.getHallTicketId())
                .hallTicketNumber(hallTicket.getHallTicketNumber())
                .status(hallTicket.getStatus())
                .studentId(student.getStudentId())
                .rollNumber(student.getRollNumber())
                .registrationNumber(student.getRegistrationNumber())
                .examinationSession(
                        hallTicket.getExaminationSession().getExaminationName())
                .courseName(student.getCourse().getCourseName())
                .semesterName(student.getSemester().getSemesterName())
                .generatedAt(hallTicket.getGeneratedAt())
                .publishedAt(hallTicket.getPublishedAt())
                .examinations(examinationDetails)
                .build();
    }
}
