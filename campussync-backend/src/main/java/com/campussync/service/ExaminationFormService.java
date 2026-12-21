package com.campussync.service;

import com.campussync.dto.request.ExaminationFormRequestDTO;
import com.campussync.dto.request.ExaminationFormReviewDTO;
import com.campussync.dto.response.ExamFeeEligibilityResponseDTO;
import com.campussync.dto.response.ExaminationFormResponseDTO;
import com.campussync.dto.response.ExaminationFormReviewResponseDTO;
import com.campussync.dto.response.ExaminationFormSubjectResponseDTO;
import com.campussync.dto.response.ExaminationSubjectPreviewDTO;
import com.campussync.entity.ExaminationForm;
import com.campussync.entity.ExaminationFormSubject;
import com.campussync.entity.ExaminationSession;
import com.campussync.entity.Student;
import com.campussync.entity.User;
import com.campussync.enums.ExaminationFormStatus;
import com.campussync.enums.RegistrationPhase;
import com.campussync.exception.ResourceNotFoundException;
import com.campussync.repository.ExaminationFormRepository;
import com.campussync.repository.ExaminationFormSubjectRepository;
import com.campussync.repository.ExaminationSessionRepository;
import com.campussync.repository.StudentRepository;
import com.campussync.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ExaminationFormService {

    private final ExaminationFormRepository formRepository;
    private final ExaminationFormSubjectRepository formSubjectRepository;
    private final StudentRepository studentRepository;
    private final ExaminationSessionService sessionService;
    private final ExamEligibilityService eligibilityService;
    private final ExaminationSessionRepository sessionRepository;
    private final UserRepository userRepository;
    private final ExaminationSubjectGenerationService subjectGenerationService;
    private final ExamFeeCalculationService examFeeCalculationService;

    @Transactional
    public ExaminationFormResponseDTO submitForm(
            String email,
            ExaminationFormRequestDTO request) {

        // 1. Find authenticated student
        Student student = studentRepository.findByUser_Email(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Student not found"));

        // 2. Validate examination session
        ExaminationSession session =
                sessionService.validateSessionForSubmission(
                        request.getExaminationSessionId());

        // Determine registration phase automatically
        RegistrationPhase registrationPhase =
                sessionService.determineRegistrationPhase(session);

        // 3. Require active examination fee configuration before form submission
        examFeeCalculationService.requireActiveFeeStructure(session);

        // 4. Check fee eligibility
        ExamFeeEligibilityResponseDTO eligibility =
                eligibilityService.checkEligibility(email);

        if (!eligibility.isEligible()) {
            throw new AccessDeniedException(
                    eligibility.getMessage());
        }

        // 5. Prevent duplicate submission
        boolean alreadySubmitted =
                formRepository.existsByStudentAndExaminationSession(
                        student, session);

        if (alreadySubmitted) {
            throw new IllegalStateException(
                    "Examination form already submitted");
        }

        // 6. Create examination form
        ExaminationForm form = ExaminationForm.builder()
                .student(student)
                .examinationSession(session)
                .submittedAt(LocalDateTime.now())
                .registrationPhase(registrationPhase)
                .status(ExaminationFormStatus.SUBMITTED)
                .build();

        // 7. Save form
        form = formRepository.save(form);

        // 8. Generate regular and backlog subjects
        subjectGenerationService.generateSubjects(form, student);

        // 9. Calculate and persist initial examination fee
        examFeeCalculationService.generateExamFee(form);

        // 10. Return response
        return mapToResponse(form);
    }

    @Transactional(readOnly = true)
    public List<ExaminationSubjectPreviewDTO> previewSubjects(
            String email,
            Long sessionId) {

        Student student = studentRepository.findByUser_Email(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Student not found"));

        ExaminationSession session =
                sessionService.validateSessionForSubmission(sessionId);

        return subjectGenerationService.previewSubjects(session, student);
    }

    @Transactional(readOnly = true)
    public List<ExaminationFormSubjectResponseDTO> getSavedSubjects(
            Long formId) {

        ExaminationForm form = findFormById(formId);
        return mapSavedSubjects(form);
    }

    @Transactional(readOnly = true)
    public List<ExaminationFormSubjectResponseDTO> getMySavedSubjects(
            Long formId,
            String email) {

        ExaminationForm form = findFormById(formId);

        if (form.getStudent() == null
                || form.getStudent().getUser() == null
                || !form.getStudent().getUser().getEmail().equals(email)) {
            throw new AccessDeniedException(
                    "You are not authorized to view this examination form"
            );
        }

        return mapSavedSubjects(form);
    }

    private ExaminationForm findFormById(Long formId) {
        return formRepository.findById(formId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Examination form not found"
                ));
    }

    private List<ExaminationFormSubjectResponseDTO> mapSavedSubjects(
            ExaminationForm form) {

        List<ExaminationFormSubject> subjects =
                formSubjectRepository
                        .findByExaminationFormOrderBySubjectSubjectNameAsc(form);

        return subjects.stream()
                .map(subject -> ExaminationFormSubjectResponseDTO.builder()
                        .formSubjectId(subject.getFormSubjectId())
                        .subjectId(subject.getSubject().getSubjectId())
                        .subjectName(subject.getSubject().getSubjectName())
                        .subjectCode(subject.getSubject().getSubjectCode())
                        .originalSemesterId(
                                subject.getOriginalSemester().getSemesterId())
                        .originalSemesterName(
                                subject.getOriginalSemester().getSemesterName())
                        .subjectCategory(subject.getSubjectCategory())
                        .build())
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ExaminationFormResponseDTO> getMyForms(
            String email) {

        Student student = studentRepository.findByUser_Email(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Student not found"));

        return formRepository
                .findByStudentOrderBySubmittedAtDesc(student)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ExaminationFormReviewResponseDTO> getFormsBySession(
            Long sessionId,
            ExaminationFormStatus status) {

        ExaminationSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Examination session not found"));

        List<ExaminationForm> forms = (status != null)
                ? formRepository.findByExaminationSessionAndStatusOrderBySubmittedAtAsc(session, status)
                : formRepository.findByExaminationSessionOrderBySubmittedAtAsc(session);

        return forms.stream()
                .map(this::mapToReviewResponse)
                .toList();
    }

    @Transactional
    public ExaminationFormReviewResponseDTO reviewForm(
            Long formId,
            ExaminationFormReviewDTO request,
            String staffEmail) {

        ExaminationForm form = formRepository.findById(formId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Examination form not found"));

        if (form.getStatus() != ExaminationFormStatus.SUBMITTED) {
            throw new IllegalStateException("Only SUBMITTED forms can be reviewed");
        }

        User reviewer = userRepository.findByEmail(staffEmail)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Reviewer user not found"));

        String decision = request.getDecision().trim().toUpperCase();

        if ("APPROVE".equals(decision)) {
            form.setStatus(ExaminationFormStatus.APPROVED);
        } else if ("REJECT".equals(decision)) {
            form.setStatus(ExaminationFormStatus.REJECTED);
        } else {
            throw new IllegalArgumentException("Decision must be APPROVE or REJECT");
        }

        form.setReviewedBy(reviewer);
        form.setReviewedAt(LocalDateTime.now());
        form.setReviewRemarks(request.getRemarks());

        formRepository.save(form);

        return mapToReviewResponse(form);
    }

    private ExaminationFormReviewResponseDTO mapToReviewResponse(
            ExaminationForm form) {

        ExaminationSession session = form.getExaminationSession();
        Student student = form.getStudent();

        String studentName = (student != null && student.getUser() != null)
                ? (student.getUser().getFirstName() + " " + student.getUser().getLastName()).trim()
                : null;

        String reviewerEmail = (form.getReviewedBy() != null)
                ? form.getReviewedBy().getEmail()
                : null;

        return ExaminationFormReviewResponseDTO.builder()
                .examinationFormId(form.getExaminationFormId())
                .examinationSessionId(session != null ? session.getExaminationSessionId() : null)
                .examinationName(session != null ? session.getExaminationName() : null)
                .studentId(student != null ? student.getStudentId() : null)
                .studentName(studentName)
                .rollNumber(student != null ? student.getRollNumber() : null)
                .submittedAt(form.getSubmittedAt())
                .status(form.getStatus())
                .reviewedBy(reviewerEmail)
                .reviewedAt(form.getReviewedAt())
                .reviewRemarks(form.getReviewRemarks())
                .build();
    }

    private ExaminationFormResponseDTO mapToResponse(
            ExaminationForm form) {

        ExaminationSession session =
                form.getExaminationSession();

        return ExaminationFormResponseDTO.builder()
                .examinationFormId(form.getExaminationFormId())
                .examinationName(session.getExaminationName())
                .semesterName(
                        session.getSemester().getSemesterName())
                .academicYear(
                        session.getAcademicYear().getName())
                .submittedAt(form.getSubmittedAt())
                .status(form.getStatus())
                .build();
    }
}
