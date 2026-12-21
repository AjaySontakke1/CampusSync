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
import com.campussync.repository.ExaminationSessionRepository;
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
 * Generates, retrieves, and publishes session-level hall tickets for approved student
 * examination forms while validating registered subject schedules and preventing duplicates.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class HallTicketService {

    private final HallTicketRepository hallTicketRepository;
    private final ExaminationFormRepository formRepository;
    private final ExaminationFormSubjectRepository formSubjectRepository;
    private final ExaminationSessionRepository sessionRepository;
    private final StudentRepository studentRepository;
    private final ExamRepository examRepository;
    private final ExaminationScheduleService examinationScheduleService;

    /**
     * Generates a {@link HallTicketStatus#GENERATED} hall ticket for one approved student.
     */
    public HallTicketResponseDTO generateHallTicket(
            Long studentId,
            Long sessionId) {

        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));

        ExaminationSession session = findSessionOrThrow(sessionId);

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

        if (hallTicketRepository.existsByStudentAndExaminationSession(student, session)) {
            throw new IllegalStateException(
                    "Hall ticket already generated for this examination session");
        }

        Set<Long> registeredSubjectIds = getRegisteredSubjectIds(form);
        List<Exam> studentExams = getStudentExams(student, session, registeredSubjectIds);
        validateSchedules(registeredSubjectIds, studentExams);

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

    /**
     * Generates hall tickets for all approved students in a session without existing tickets.
     */
    public List<HallTicketResponseDTO> generateHallTicketsForSession(Long sessionId) {

        ExaminationSession session = findSessionOrThrow(sessionId);

        List<ExaminationForm> approvedForms = formRepository
                .findByExaminationSessionAndStatusOrderBySubmittedAtAsc(
                        session,
                        ExaminationFormStatus.APPROVED);

        return approvedForms.stream()
                .filter(form -> !hallTicketRepository
                        .existsByStudentAndExaminationSession(form.getStudent(), session))
                .map(form -> generateHallTicket(form.getStudent().getStudentId(), sessionId))
                .toList();
    }

    /**
     * Returns all hall tickets generated for the given examination session.
     */
    @Transactional(readOnly = true)
    public List<HallTicketResponseDTO> getHallTicketsBySession(Long sessionId) {

        ExaminationSession session = findSessionOrThrow(sessionId);

        return hallTicketRepository.findByExaminationSession(session)
                .stream()
                .map(ticket -> mapToResponse(ticket, getStudentExams(ticket)))
                .toList();
    }

    /**
     * Publishes an individual {@link HallTicketStatus#GENERATED} hall ticket.
     */
    public HallTicketResponseDTO publishHallTicket(Long hallTicketId) {

        HallTicket ticket = hallTicketRepository.findById(hallTicketId)
                .orElseThrow(() -> new ResourceNotFoundException("Hall ticket not found"));

        if (ticket.getStatus() != HallTicketStatus.GENERATED) {
            throw new IllegalStateException(
                    "Only generated hall tickets can be published");
        }

        List<Exam> exams = getAndValidateStudentExams(ticket);

        ticket.setStatus(HallTicketStatus.PUBLISHED);
        ticket.setPublishedAt(LocalDateTime.now());
        ticket = hallTicketRepository.save(ticket);

        return mapToResponse(ticket, exams);
    }

    /**
     * Publishes all {@link HallTicketStatus#GENERATED} hall tickets for the given session.
     */
    public int publishAllHallTickets(Long sessionId) {

        ExaminationSession session = findSessionOrThrow(sessionId);

        List<HallTicket> generatedTickets = hallTicketRepository
                .findByExaminationSession(session)
                .stream()
                .filter(ticket -> ticket.getStatus() == HallTicketStatus.GENERATED)
                .toList();

        LocalDateTime publishedAt = LocalDateTime.now();

        for (HallTicket ticket : generatedTickets) {
            getAndValidateStudentExams(ticket);
            ticket.setStatus(HallTicketStatus.PUBLISHED);
            ticket.setPublishedAt(publishedAt);
        }

        hallTicketRepository.saveAll(generatedTickets);

        return generatedTickets.size();
    }

    /**
     * Returns all {@link HallTicketStatus#PUBLISHED} hall tickets belonging to the student.
     */
    @Transactional(readOnly = true)
    public List<HallTicketResponseDTO> getMyPublishedHallTickets(String email) {

        Student student = findStudentByEmail(email);

        return hallTicketRepository
                .findByStudentAndStatusOrderByGeneratedAtDesc(student, HallTicketStatus.PUBLISHED)
                .stream()
                .map(ticket -> mapToResponse(ticket, getStudentExams(ticket)))
                .toList();
    }

    /**
     * Returns one {@link HallTicketStatus#PUBLISHED} hall ticket owned by the authenticated student.
     */
    @Transactional(readOnly = true)
    public HallTicketResponseDTO getMyPublishedHallTicket(
            Long hallTicketId,
            String email) {

        Student student = findStudentByEmail(email);

        HallTicket ticket = hallTicketRepository
                .findByHallTicketIdAndStudentAndStatus(
                        hallTicketId,
                        student,
                        HallTicketStatus.PUBLISHED)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Published hall ticket not found"));

        return mapToResponse(ticket, getStudentExams(ticket));
    }

    private Student findStudentByEmail(String email) {
        return studentRepository.findByUserEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));
    }

    private ExaminationSession findSessionOrThrow(Long sessionId) {
        return sessionRepository.findById(sessionId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Examination session not found"));
    }

    private List<Exam> getAndValidateStudentExams(HallTicket ticket) {
        Set<Long> registeredSubjectIds = getRegisteredSubjectIds(ticket);
        List<Exam> exams = getStudentExams(
                ticket.getStudent(),
                ticket.getExaminationSession(),
                registeredSubjectIds);
        validateSchedules(registeredSubjectIds, exams);
        return exams;
    }

    private Set<Long> getRegisteredSubjectIds(HallTicket ticket) {

        ExaminationForm form = formRepository
                .findByStudentAndExaminationSession_ExaminationSessionId(
                        ticket.getStudent(),
                        ticket.getExaminationSession().getExaminationSessionId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Examination form not found"));

        return getRegisteredSubjectIds(form);
    }

    private Set<Long> getRegisteredSubjectIds(ExaminationForm form) {

        List<ExaminationFormSubject> subjects = formSubjectRepository
                .findByExaminationFormOrderBySubjectSubjectNameAsc(form);

        if (subjects.isEmpty()) {
            throw new IllegalStateException(
                    "No examination subjects found for this student");
        }

        return subjects.stream()
                .map(formSubject -> formSubject.getSubject().getSubjectId())
                .collect(Collectors.toSet());
    }

    private List<Exam> getStudentExams(HallTicket ticket) {
        return getStudentExams(
                ticket.getStudent(),
                ticket.getExaminationSession(),
                getRegisteredSubjectIds(ticket));
    }

    private List<Exam> getStudentExams(
            Student student,
            ExaminationSession session,
            Set<Long> registeredSubjectIds) {

        if (student.getDivision() == null || student.getDivision().isBlank()) {
            throw new IllegalArgumentException("Student division is not assigned");
        }

        String normalizedDivision = student.getDivision().trim();

        return examRepository
                .findByExaminationSessionAndActiveTrue(session)
                .stream()
                .filter(exam -> registeredSubjectIds.contains(exam.getSubject().getSubjectId()))
                .filter(exam -> Objects.equals(
                        exam.getCourse().getCourseId(),
                        student.getCourse().getCourseId()))
                .filter(exam -> exam.getDivision() != null
                        && exam.getDivision().equalsIgnoreCase(normalizedDivision))
                .sorted(Comparator.comparing(Exam::getExamDate)
                        .thenComparing(Exam::getStartTime))
                .toList();
    }

    private void validateSchedules(
            Set<Long> registeredSubjectIds,
            List<Exam> studentExams) {

        Set<Long> scheduledSubjectIds = studentExams.stream()
                .map(exam -> exam.getSubject().getSubjectId())
                .collect(Collectors.toSet());

        boolean missingSchedule = registeredSubjectIds.stream()
                .anyMatch(subjectId -> !scheduledSubjectIds.contains(subjectId));

        if (missingSchedule) {
            throw new IllegalStateException(
                    "Examination schedules are missing for one or more registered subjects");
        }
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
            HallTicket ticket,
            List<Exam> exams) {

        Student student = ticket.getStudent();

        String studentName = (student.getUser() != null)
                ? (student.getUser().getFirstName() + " " + student.getUser().getLastName()).trim()
                : null;

        List<ExamScheduleResponseDTO> examinationDetails = exams.stream()
                .map(examinationScheduleService::toResponse)
                .toList();

        return HallTicketResponseDTO.builder()
                .hallTicketId(ticket.getHallTicketId())
                .hallTicketNumber(ticket.getHallTicketNumber())
                .status(ticket.getStatus())
                .studentId(student.getStudentId())
                .studentName(studentName)
                .rollNumber(student.getRollNumber())
                .registrationNumber(student.getRegistrationNumber())
                .examinationSession(
                        ticket.getExaminationSession().getExaminationName())
                .courseName(student.getCourse().getCourseName())
                .semesterName(student.getSemester().getSemesterName())
                .generatedAt(ticket.getGeneratedAt())
                .publishedAt(ticket.getPublishedAt())
                .examinations(examinationDetails)
                .build();
    }
}
