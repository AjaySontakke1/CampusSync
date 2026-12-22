package com.campussync.service;

import com.campussync.dto.request.ExamScheduleRequestDTO;
import com.campussync.dto.response.ExamScheduleResponseDTO;
import com.campussync.entity.AcademicYear;
import com.campussync.entity.Course;
import com.campussync.entity.Exam;
import com.campussync.entity.ExaminationSession;
import com.campussync.entity.Semester;
import com.campussync.entity.Student;
import com.campussync.entity.Subject;
import com.campussync.enums.ExamSessionStatus;
import com.campussync.exception.ResourceNotFoundException;
import com.campussync.repository.AcademicYearRepository;
import com.campussync.repository.CourseRepository;
import com.campussync.repository.ExamRepository;
import com.campussync.repository.ExaminationSessionRepository;
import com.campussync.repository.SemesterRepository;
import com.campussync.repository.StudentRepository;
import com.campussync.repository.SubjectRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Manages examination schedules (creation, modification, soft-cancellation, and queries)
 * with entity integrity and division/room time-overlap conflict checks.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class ExaminationScheduleService {

    private final ExamRepository examRepository;
    private final CourseRepository courseRepository;
    private final SemesterRepository semesterRepository;
    private final SubjectRepository subjectRepository;
    private final AcademicYearRepository academicYearRepository;
    private final ExaminationSessionRepository sessionRepository;
    private final StudentRepository studentRepository;

    private record ValidatedExamInputs(
            Course course,
            Semester semester,
            Subject subject,
            AcademicYear academicYear,
            ExaminationSession session,
            String normalizedDivision,
            String normalizedRoom
    ) {}

    /**
     * Schedules a new examination after validating entity relationships and time-slot conflicts.
     */
    public ExamScheduleResponseDTO createExam(ExamScheduleRequestDTO request) {

        ValidatedExamInputs inputs = validateAndResolve(request, null);

        Exam exam = Exam.builder()
                .title(request.getTitle().trim())
                .examType(request.getExamType())
                .course(inputs.course())
                .semester(inputs.semester())
                .subject(inputs.subject())
                .academicYear(inputs.academicYear())
                .examinationSession(inputs.session())
                .division(inputs.normalizedDivision())
                .examDate(request.getExamDate())
                .startTime(request.getStartTime())
                .endTime(request.getEndTime())
                .roomNumber(inputs.normalizedRoom())
                .maxMarks(request.getMaxMarks() != null ? request.getMaxMarks() : 100)
                .active(true)
                .build();

        return mapToResponse(examRepository.save(exam));
    }

    /**
     * Updates an active examination schedule while excluding it from its own conflict check.
     */
    public ExamScheduleResponseDTO updateExam(
            Long examId,
            ExamScheduleRequestDTO request) {

        Exam exam = examRepository.findByExamIdAndActiveTrue(examId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Active examination not found"));

        ValidatedExamInputs inputs = validateAndResolve(request, examId);

        exam.setTitle(request.getTitle().trim());
        exam.setExamType(request.getExamType());
        exam.setCourse(inputs.course());
        exam.setSemester(inputs.semester());
        exam.setSubject(inputs.subject());
        exam.setAcademicYear(inputs.academicYear());
        exam.setExaminationSession(inputs.session());
        exam.setDivision(inputs.normalizedDivision());
        exam.setExamDate(request.getExamDate());
        exam.setStartTime(request.getStartTime());
        exam.setEndTime(request.getEndTime());
        exam.setRoomNumber(inputs.normalizedRoom());
        if (request.getMaxMarks() != null) {
            exam.setMaxMarks(request.getMaxMarks());
        } else if (exam.getMaxMarks() == null) {
            exam.setMaxMarks(100);
        }

        return mapToResponse(examRepository.save(exam));
    }

    /**
     * Soft-cancels an active examination schedule by marking it inactive.
     */
    public void cancelExam(Long examId) {

        Exam exam = examRepository.findByExamIdAndActiveTrue(examId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Active examination not found"));

        exam.setActive(false);
        examRepository.save(exam);
    }

    /**
     * Returns all active examination schedules.
     */
    @Transactional(readOnly = true)
    public List<ExamScheduleResponseDTO> getAllExams() {

        return examRepository.findByActiveTrue()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    /**
     * Returns active examination schedules belonging to the given examination session.
     */
    @Transactional(readOnly = true)
    public List<ExamScheduleResponseDTO> getExamsBySession(Long sessionId) {

        ExaminationSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Examination session not found"));

        return examRepository.findByExaminationSessionAndActiveTrue(session)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    /**
     * Returns active examination schedules for the authenticated student's cohort and division
     * within active academic years, sorted chronologically.
     */
    @Transactional(readOnly = true)
    public List<ExamScheduleResponseDTO> getMyExamSchedule(String email) {

        Student student = studentRepository.findByUserEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));

        if (student.getDivision() == null || student.getDivision().isBlank()) {
            throw new IllegalArgumentException("Student division is not assigned");
        }

        String normalizedDivision = student.getDivision().trim().toUpperCase();

        return examRepository
                .findByCourseAndSemesterAndDivisionAndActiveTrue(
                        student.getCourse(),
                        student.getSemester(),
                        normalizedDivision
                )
                .stream()
                .filter(exam -> exam.getAcademicYear().isActive())
                .sorted(Comparator.comparing(Exam::getExamDate)
                        .thenComparing(Exam::getStartTime))
                .map(this::mapToResponse)
                .toList();
    }

    private ValidatedExamInputs validateAndResolve(
            ExamScheduleRequestDTO request,
            Long excludedExamId) {

        validateDateAndTime(request);

        Course course = courseRepository.findById(request.getCourseId())
                .orElseThrow(() -> new ResourceNotFoundException("Course not found"));
        if (!course.isActive()) {
            throw new IllegalArgumentException("Course is inactive");
        }

        Semester semester = semesterRepository.findById(request.getSemesterId())
                .orElseThrow(() -> new ResourceNotFoundException("Semester not found"));
        if (!semester.isActive()) {
            throw new IllegalArgumentException("Semester is inactive");
        }
        if (!Objects.equals(semester.getCourse().getCourseId(), course.getCourseId())) {
            throw new IllegalArgumentException("Semester does not belong to selected course");
        }

        Subject subject = subjectRepository.findById(request.getSubjectId())
                .orElseThrow(() -> new ResourceNotFoundException("Subject not found"));
        if (!subject.isActive()) {
            throw new IllegalArgumentException("Subject is inactive");
        }
        if (!Objects.equals(subject.getSemester().getSemesterId(), semester.getSemesterId())) {
            throw new IllegalArgumentException("Subject does not belong to selected semester");
        }

        AcademicYear academicYear = academicYearRepository.findById(request.getAcademicYearId())
                .orElseThrow(() -> new ResourceNotFoundException("Academic year not found"));
        if (!academicYear.isActive()) {
            throw new IllegalArgumentException("Academic year is inactive");
        }
        if (academicYear.getEndDate().isBefore(academicYear.getStartDate())) {
            throw new IllegalArgumentException("Invalid academic year date range");
        }
        if (request.getExamDate().isBefore(academicYear.getStartDate())
                || request.getExamDate().isAfter(academicYear.getEndDate())) {
            throw new IllegalArgumentException("Examination date must fall within academic year");
        }

        ExaminationSession session = sessionRepository.findById(request.getExaminationSessionId())
                .orElseThrow(() -> new ResourceNotFoundException("Examination session not found"));
        if (!Objects.equals(session.getSemester().getSemesterId(), semester.getSemesterId())) {
            throw new IllegalArgumentException(
                    "Examination session does not belong to selected semester");
        }
        if (!Objects.equals(
                session.getAcademicYear().getAcademicYearId(),
                academicYear.getAcademicYearId())) {
            throw new IllegalArgumentException(
                    "Examination session does not belong to selected academic year");
        }
        if (!session.getSemester().isActive() || !session.getAcademicYear().isActive()) {
            throw new IllegalArgumentException(
                    "Cannot schedule examination for inactive semester or academic year");
        }
        if (session.getStatus() == ExamSessionStatus.COMPLETED) {
            throw new IllegalArgumentException(
                    "Cannot schedule or update an examination for a completed session");
        }

        String normalizedDivision = request.getDivision().trim().toUpperCase();
        String normalizedRoom = normalizeRoom(request.getRoomNumber());

        checkScheduleConflict(
                course.getCourseId(),
                semester.getSemesterId(),
                academicYear.getAcademicYearId(),
                request.getExamDate(),
                request.getStartTime(),
                request.getEndTime(),
                normalizedDivision,
                normalizedRoom,
                excludedExamId
        );

        return new ValidatedExamInputs(
                course,
                semester,
                subject,
                academicYear,
                session,
                normalizedDivision,
                normalizedRoom
        );
    }

    private void validateDateAndTime(ExamScheduleRequestDTO request) {

        if (request.getStartTime() == null || request.getEndTime() == null) {
            throw new IllegalArgumentException("Start time and end time are required");
        }

        if (!request.getEndTime().isAfter(request.getStartTime())) {
            throw new IllegalArgumentException("End time must be later than start time");
        }

        if (request.getExamDate() == null) {
            throw new IllegalArgumentException("Examination date is required");
        }

        if (request.getExamDate().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Examination date cannot be in the past");
        }

        if (request.getTitle() == null || request.getTitle().isBlank()) {
            throw new IllegalArgumentException("Examination title is required");
        }

        if (request.getDivision() == null || request.getDivision().isBlank()) {
            throw new IllegalArgumentException("Division is required");
        }
    }

    private void checkScheduleConflict(
            Long courseId,
            Long semesterId,
            Long academicYearId,
            LocalDate examDate,
            LocalTime startTime,
            LocalTime endTime,
            String division,
            String normalizedRoom,
            Long excludedExamId) {

        List<Exam> existingExams = examRepository.findByExamDateAndActiveTrue(examDate);

        for (Exam existing : existingExams) {

            if (excludedExamId != null && Objects.equals(existing.getExamId(), excludedExamId)) {
                continue;
            }

            boolean overlapping = startTime.isBefore(existing.getEndTime())
                    && endTime.isAfter(existing.getStartTime());
            if (!overlapping) {
                continue;
            }

            boolean sameCohortDivision =
                    Objects.equals(existing.getCourse().getCourseId(), courseId)
                    && Objects.equals(existing.getSemester().getSemesterId(), semesterId)
                    && Objects.equals(existing.getAcademicYear().getAcademicYearId(), academicYearId)
                    && existing.getDivision().equalsIgnoreCase(division);

            if (sameCohortDivision) {
                throw new IllegalArgumentException(
                        "Another examination is already scheduled for this division during this time");
            }

            boolean sameRoom = normalizedRoom != null
                    && existing.getRoomNumber() != null
                    && existing.getRoomNumber().equalsIgnoreCase(normalizedRoom);

            if (sameRoom) {
                throw new IllegalArgumentException(
                        "Examination room is already occupied during this time");
            }
        }
    }

    private String normalizeRoom(String roomNumber) {

        if (roomNumber == null || roomNumber.isBlank()) {
            return null;
        }

        return roomNumber.trim().toUpperCase();
    }

    /**
     * Converts an {@link Exam} entity into its {@link ExamScheduleResponseDTO} representation.
     */
    public ExamScheduleResponseDTO toResponse(Exam exam) {
        return mapToResponse(exam);
    }

    private ExamScheduleResponseDTO mapToResponse(Exam exam) {

        return ExamScheduleResponseDTO.builder()
                .examId(exam.getExamId())
                .title(exam.getTitle())
                .examType(exam.getExamType())
                .courseId(exam.getCourse().getCourseId())
                .courseName(exam.getCourse().getCourseName())
                .semesterId(exam.getSemester().getSemesterId())
                .semesterName(exam.getSemester().getSemesterName())
                .subjectId(exam.getSubject().getSubjectId())
                .subjectName(exam.getSubject().getSubjectName())
                .subjectCode(exam.getSubject().getSubjectCode())
                .academicYearId(exam.getAcademicYear().getAcademicYearId())
                .academicYear(exam.getAcademicYear().getName())
                .examinationSessionId(exam.getExaminationSession().getExaminationSessionId())
                .division(exam.getDivision())
                .examDate(exam.getExamDate())
                .startTime(exam.getStartTime())
                .endTime(exam.getEndTime())
                .roomNumber(exam.getRoomNumber())
                .maxMarks(exam.getMaxMarks())
                .active(exam.isActive())
                .build();
    }
}
