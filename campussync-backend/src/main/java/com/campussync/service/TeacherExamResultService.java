package com.campussync.service;

import com.campussync.dto.request.ExamMarksEntryRequestDTO;
import com.campussync.dto.response.ExamMarksEntryResponseDTO;
import com.campussync.dto.response.ExamStudentResponseDTO;
import com.campussync.dto.response.TeacherExamResponseDTO;
import com.campussync.entity.CourseEnrollment;
import com.campussync.entity.Exam;
import com.campussync.entity.ExamResult;
import com.campussync.entity.Student;
import com.campussync.entity.Teacher;
import com.campussync.entity.TeacherSubjectAssignment;
import com.campussync.entity.User;
import com.campussync.enums.ResultStatus;
import com.campussync.enums.ResultWorkflowStatus;
import com.campussync.exception.ResourceNotFoundException;
import com.campussync.repository.CourseEnrollmentRepository;
import com.campussync.repository.ExamRepository;
import com.campussync.repository.ExamResultRepository;
import com.campussync.repository.StudentRepository;
import com.campussync.repository.TeacherRepository;
import com.campussync.repository.TeacherSubjectAssignmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Handles teacher-side examination marks entry, draft updates, student eligibility lookups,
 * and submission for review, restricted strictly to active subject assignments.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class TeacherExamResultService {

    private static final double PASS_PERCENTAGE = 40.0;

    private final ExamRepository examRepository;
    private final ExamResultRepository examResultRepository;
    private final TeacherRepository teacherRepository;
    private final TeacherSubjectAssignmentRepository assignmentRepository;
    private final CourseEnrollmentRepository enrollmentRepository;
    private final StudentRepository studentRepository;

    public record MarksEvaluation(
            Integer marksObtained,
            ResultStatus status,
            String grade
    ) {}

    /**
     * Returns active examinations matching the authenticated teacher's active subject assignments.
     */
    @Transactional(readOnly = true)
    public List<TeacherExamResponseDTO> getAssignedExams(String teacherEmail) {

        Teacher teacher = findTeacherByEmail(teacherEmail);
        List<TeacherSubjectAssignment> activeAssignments =
                assignmentRepository.findByTeacherAndActiveTrue(teacher);

        if (activeAssignments.isEmpty()) {
            return List.of();
        }

        return examRepository.findByActiveTrue()
                .stream()
                .filter(exam -> activeAssignments.stream()
                        .anyMatch(assignment -> matchesAssignment(exam, assignment)))
                .sorted(Comparator.comparing(Exam::getExamDate)
                        .thenComparing(Exam::getStartTime))
                .map(this::mapToTeacherExamResponse)
                .toList();
    }

    /**
     * Returns actively enrolled students eligible for the specified assigned examination.
     */
    @Transactional(readOnly = true)
    public List<ExamStudentResponseDTO> getEligibleStudents(
            Long examId,
            String teacherEmail) {

        Teacher teacher = findTeacherByEmail(teacherEmail);
        Exam exam = findActiveExam(examId);
        verifyTeacherAssigned(teacher, exam);

        List<CourseEnrollment> enrollments = findActiveEnrollmentsForExam(exam);

        Set<Long> enteredStudentIds = examResultRepository.findByExam(exam)
                .stream()
                .map(result -> result.getStudent().getStudentId())
                .collect(Collectors.toSet());

        return enrollments.stream()
                .sorted(Comparator.comparing(
                        enrollment -> enrollment.getStudent().getRollNumber(),
                        Comparator.nullsLast(String::compareToIgnoreCase)))
                .map(enrollment -> {
                    Student student = enrollment.getStudent();
                    return ExamStudentResponseDTO.builder()
                            .studentId(student.getStudentId())
                            .rollNumber(student.getRollNumber())
                            .registrationNumber(student.getRegistrationNumber())
                            .studentName(formatStudentName(student))
                            .email(student.getUser() != null ? student.getUser().getEmail() : null)
                            .division(enrollment.getDivision())
                            .marksAlreadyEntered(enteredStudentIds.contains(student.getStudentId()))
                            .build();
                })
                .toList();
    }

    /**
     * Returns all entered result rows for an assigned examination.
     */
    @Transactional(readOnly = true)
    public List<ExamMarksEntryResponseDTO> getExamResults(
            Long examId,
            String teacherEmail) {

        Teacher teacher = findTeacherByEmail(teacherEmail);
        Exam exam = findActiveExam(examId);
        verifyTeacherAssigned(teacher, exam);

        return examResultRepository.findByExam(exam)
                .stream()
                .sorted(Comparator.comparing(
                        result -> result.getStudent().getRollNumber(),
                        Comparator.nullsLast(String::compareToIgnoreCase)))
                .map(this::mapToMarksResponse)
                .toList();
    }

    /**
     * Enters initial examination marks or absence status as {@link ResultWorkflowStatus#DRAFT}.
     */
    public ExamMarksEntryResponseDTO enterMarks(
            Long examId,
            ExamMarksEntryRequestDTO request,
            String teacherEmail) {

        Teacher teacher = findTeacherByEmail(teacherEmail);
        Exam exam = findActiveExam(examId);
        verifyTeacherAssigned(teacher, exam);

        Student student = studentRepository.findById(request.getStudentId())
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));

        verifyStudentEligible(student, exam);

        if (examResultRepository.existsByExamAndStudent(exam, student)) {
            throw new IllegalStateException(
                    "Result has already been entered for this student and examination");
        }

        MarksEvaluation evaluation = evaluateMarks(request, exam.getMaxMarks());

        ExamResult result = ExamResult.builder()
                .exam(exam)
                .student(student)
                .marksObtained(evaluation.marksObtained())
                .maxMarks(exam.getMaxMarks())
                .grade(evaluation.grade())
                .status(evaluation.status())
                .remarks(normalizeRemarks(request.getRemarks()))
                .workflowStatus(ResultWorkflowStatus.DRAFT)
                .enteredBy(teacher)
                .published(false)
                .build();

        return mapToMarksResponse(examResultRepository.save(result));
    }

    /**
     * Updates marks for a {@link ResultWorkflowStatus#DRAFT} or {@link ResultWorkflowStatus#REJECTED} result.
     */
    public ExamMarksEntryResponseDTO updateDraftMarks(
            Long resultId,
            ExamMarksEntryRequestDTO request,
            String teacherEmail) {

        Teacher teacher = findTeacherByEmail(teacherEmail);
        ExamResult result = examResultRepository.findById(resultId)
                .orElseThrow(() -> new ResourceNotFoundException("Examination result not found"));

        Exam exam = result.getExam();
        if (!exam.isActive()) {
            throw new IllegalStateException("Cannot update results for an inactive examination");
        }
        verifyTeacherAssigned(teacher, exam);

        if (request.getStudentId() != null
                && !Objects.equals(result.getStudent().getStudentId(), request.getStudentId())) {
            throw new IllegalArgumentException(
                    "Student cannot be changed on an existing result entry");
        }

        if (result.getWorkflowStatus() != ResultWorkflowStatus.DRAFT
                && result.getWorkflowStatus() != ResultWorkflowStatus.REJECTED) {
            throw new IllegalStateException(
                    "Only DRAFT or REJECTED results can be modified by the teacher");
        }

        Integer maxMarks = result.getMaxMarks() != null ? result.getMaxMarks() : exam.getMaxMarks();
        MarksEvaluation evaluation = evaluateMarks(request, maxMarks);

        result.setMarksObtained(evaluation.marksObtained());
        result.setMaxMarks(maxMarks);
        result.setGrade(evaluation.grade());
        result.setStatus(evaluation.status());
        result.setRemarks(normalizeRemarks(request.getRemarks()));
        result.setEnteredBy(teacher);
        result.setWorkflowStatus(ResultWorkflowStatus.DRAFT);
        result.setRejectionReason(null);

        return mapToMarksResponse(examResultRepository.save(result));
    }

    /**
     * Submits all {@link ResultWorkflowStatus#DRAFT} and {@link ResultWorkflowStatus#REJECTED}
     * results for the assigned examination to admin review.
     */
    public List<ExamMarksEntryResponseDTO> submitExamResults(
            Long examId,
            String teacherEmail) {

        Teacher teacher = findTeacherByEmail(teacherEmail);
        Exam exam = findActiveExam(examId);
        verifyTeacherAssigned(teacher, exam);

        List<CourseEnrollment> enrollments = findActiveEnrollmentsForExam(exam);
        if (enrollments.isEmpty()) {
            throw new IllegalStateException(
                    "No actively enrolled students found for this examination");
        }

        List<ExamResult> examResults = examResultRepository.findByExam(exam);
        if (examResults.isEmpty()) {
            throw new IllegalStateException("No results entered to submit for this examination");
        }

        Set<Long> enteredStudentIds = examResults.stream()
                .map(result -> result.getStudent().getStudentId())
                .collect(Collectors.toSet());

        List<String> missingRollNumbers = enrollments.stream()
                .map(CourseEnrollment::getStudent)
                .filter(student -> !enteredStudentIds.contains(student.getStudentId()))
                .map(student -> student.getRollNumber() != null
                        ? student.getRollNumber()
                        : "ID-" + student.getStudentId())
                .sorted()
                .toList();

        if (!missingRollNumbers.isEmpty()) {
            throw new IllegalStateException(
                    "Marks are missing for students: " + String.join(", ", missingRollNumbers));
        }

        List<ExamResult> submittable = examResults.stream()
                .filter(result -> result.getWorkflowStatus() == ResultWorkflowStatus.DRAFT
                        || result.getWorkflowStatus() == ResultWorkflowStatus.REJECTED)
                .toList();

        if (submittable.isEmpty()) {
            throw new IllegalStateException(
                    "No DRAFT or REJECTED results available to submit for this examination");
        }

        LocalDateTime now = LocalDateTime.now();
        for (ExamResult result : submittable) {
            result.setWorkflowStatus(ResultWorkflowStatus.SUBMITTED);
            result.setSubmittedAt(now);
            result.setRejectionReason(null);
            result.setEnteredBy(teacher);
        }

        return examResultRepository.saveAll(submittable)
                .stream()
                .map(this::mapToMarksResponse)
                .toList();
    }

    private Teacher findTeacherByEmail(String email) {
        return teacherRepository.findByUserEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Teacher profile not found"));
    }

    private Exam findActiveExam(Long examId) {
        return examRepository.findByExamIdAndActiveTrue(examId)
                .orElseThrow(() -> new ResourceNotFoundException("Active examination not found"));
    }

    private List<CourseEnrollment> findActiveEnrollmentsForExam(Exam exam) {
        return enrollmentRepository
                .findByCourseAndSemesterAndAcademicYearAndDivisionAndActiveTrue(
                        exam.getCourse(),
                        exam.getSemester(),
                        exam.getAcademicYear(),
                        exam.getDivision()
                );
    }

    private void verifyTeacherAssigned(Teacher teacher, Exam exam) {
        boolean assigned = assignmentRepository
                .existsByTeacherAndSubjectAndCourseAndSemesterAndAcademicYearAndDivisionAndActiveTrue(
                        teacher,
                        exam.getSubject(),
                        exam.getCourse(),
                        exam.getSemester(),
                        exam.getAcademicYear(),
                        exam.getDivision()
                );

        if (!assigned) {
            throw new AccessDeniedException(
                    "You are not assigned to enter marks for this examination");
        }
    }

    private boolean matchesAssignment(Exam exam, TeacherSubjectAssignment assignment) {
        return Objects.equals(exam.getSubject().getSubjectId(), assignment.getSubject().getSubjectId())
                && Objects.equals(exam.getCourse().getCourseId(), assignment.getCourse().getCourseId())
                && Objects.equals(exam.getSemester().getSemesterId(), assignment.getSemester().getSemesterId())
                && Objects.equals(
                        exam.getAcademicYear().getAcademicYearId(),
                        assignment.getAcademicYear().getAcademicYearId())
                && exam.getDivision() != null
                && assignment.getDivision() != null
                && exam.getDivision().equalsIgnoreCase(assignment.getDivision().trim());
    }

    private void verifyStudentEligible(Student student, Exam exam) {
        boolean enrolled = enrollmentRepository
                .existsByStudentAndCourseAndSemesterAndAcademicYearAndDivisionAndActiveTrue(
                        student,
                        exam.getCourse(),
                        exam.getSemester(),
                        exam.getAcademicYear(),
                        exam.getDivision()
                );

        if (!enrolled) {
            throw new IllegalArgumentException(
                    "Student does not have an active enrollment for this examination");
        }
    }

    private MarksEvaluation evaluateMarks(ExamMarksEntryRequestDTO request, Integer maxMarks) {

        if (maxMarks == null || maxMarks <= 0) {
            throw new IllegalStateException("Examination maximum marks must be positive");
        }

        if (request.isAbsent()) {
            if (request.getMarksObtained() != null) {
                throw new IllegalArgumentException(
                        "Marks obtained must be null when student is marked absent");
            }
            return new MarksEvaluation(null, ResultStatus.ABSENT, "AB");
        }

        Integer marks = request.getMarksObtained();
        if (marks == null) {
            throw new IllegalArgumentException(
                    "Marks obtained is required when student is not absent");
        }

        if (marks < 0) {
            throw new IllegalArgumentException("Marks obtained cannot be negative");
        }

        if (marks > maxMarks) {
            throw new IllegalArgumentException(
                    "Marks obtained cannot exceed maximum marks (" + maxMarks + ")");
        }

        return evaluateScoredMarks(marks, maxMarks);
    }

    /**
     * Validates and evaluates corrected numeric marks using the standard grading rules.
     */
    public MarksEvaluation evaluateCorrectedMarks(
            Integer marks,
            Integer maxMarks) {

        if (maxMarks == null || maxMarks <= 0) {
            throw new IllegalArgumentException("Maximum marks must be positive");
        }

        if (marks == null || marks < 0 || marks > maxMarks) {
            throw new IllegalArgumentException(
                    "Corrected marks must be between 0 and " + maxMarks);
        }

        return evaluateScoredMarks(marks, maxMarks);
    }

    private MarksEvaluation evaluateScoredMarks(int marks, int maxMarks) {
        double percentage = (marks * 100.0) / maxMarks;
        ResultStatus status = percentage >= PASS_PERCENTAGE
                ? ResultStatus.PASS
                : ResultStatus.FAIL;

        return new MarksEvaluation(marks, status, calculateGrade(percentage));
    }

    private String calculateGrade(double percentage) {
        if (percentage >= 90.0) {
            return "A+";
        }
        if (percentage >= 80.0) {
            return "A";
        }
        if (percentage >= 70.0) {
            return "B+";
        }
        if (percentage >= 60.0) {
            return "B";
        }
        if (percentage >= 50.0) {
            return "C";
        }
        if (percentage >= PASS_PERCENTAGE) {
            return "D";
        }
        return "F";
    }

    private String normalizeRemarks(String remarks) {
        if (remarks == null || remarks.isBlank()) {
            return null;
        }
        return remarks.trim();
    }

    private String formatStudentName(Student student) {
        User user = student.getUser();
        if (user == null) {
            return null;
        }
        return (user.getFirstName() + " " + user.getLastName()).trim();
    }

    private TeacherExamResponseDTO mapToTeacherExamResponse(Exam exam) {
        return TeacherExamResponseDTO.builder()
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
                .maxMarks(exam.getMaxMarks())
                .active(exam.isActive())
                .build();
    }

    private ExamMarksEntryResponseDTO mapToMarksResponse(ExamResult result) {
        Exam exam = result.getExam();
        Student student = result.getStudent();

        return ExamMarksEntryResponseDTO.builder()
                .resultId(result.getResultId())
                .examId(exam.getExamId())
                .examTitle(exam.getTitle())
                .subjectName(exam.getSubject().getSubjectName())
                .subjectCode(exam.getSubject().getSubjectCode())
                .studentId(student.getStudentId())
                .rollNumber(student.getRollNumber())
                .studentName(formatStudentName(student))
                .marksObtained(result.getMarksObtained())
                .maxMarks(result.getMaxMarks())
                .grade(result.getGrade())
                .status(result.getStatus())
                .workflowStatus(result.getWorkflowStatus())
                .remarks(result.getRemarks())
                .rejectionReason(result.getRejectionReason())
                .submittedAt(result.getSubmittedAt())
                .build();
    }
}
