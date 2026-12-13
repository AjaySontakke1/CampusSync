package com.campussync.service;

import com.campussync.dto.response.ExaminationFormSubjectAuditResponseDTO;
import com.campussync.entity.*;
import com.campussync.enums.ExaminationFormStatus;
import com.campussync.enums.ExaminationSubjectAuditAction;
import com.campussync.enums.ExaminationSubjectCategory;
import com.campussync.enums.ResultStatus;
import com.campussync.exception.ResourceNotFoundException;
import com.campussync.repository.*;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class ExaminationSubjectCorrectionService {

    private final ExaminationFormRepository formRepository;
    private final ExaminationFormSubjectRepository formSubjectRepository;
    private final ExaminationFormSubjectAuditRepository auditRepository;
    private final SubjectRepository subjectRepository;
    private final UserRepository userRepository;
    private final CourseEnrollmentRepository courseEnrollmentRepository;
    private final SemesterOfferingRepository semesterOfferingRepository;
    private final SemesterSubjectAssignmentRepository semesterSubjectAssignmentRepository;
    private final ExamResultRepository examResultRepository;

    // 1. Add a subject to a submitted examination form.
    @Transactional
    public Long addSubject(
            Long formId,
            Long subjectId,
            ExaminationSubjectCategory category,
            String reason,
            String staffEmail) {

        validateReason(reason);

        if (category == null) {
            throw new IllegalArgumentException(
                    "Subject category is required"
            );
        }

        ExaminationForm form = getEditableForm(formId);

        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Subject not found")
                );

        validateSubjectEligibility(form, subject, category);

        User staff = getStaff(staffEmail);

        boolean alreadyExists =
                formSubjectRepository
                        .existsByExaminationFormAndSubjectSubjectId(
                                form,
                                subjectId
                        );

        if (alreadyExists) {
            throw new IllegalStateException(
                    "Subject already exists in this examination form"
            );
        }

        ExaminationFormSubject formSubject =
                ExaminationFormSubject.builder()
                        .examinationForm(form)
                        .subject(subject)
                        .originalSemester(subject.getSemester())
                        .subjectCategory(category)
                        .build();

        formSubject = formSubjectRepository.save(formSubject);

        saveAudit(
                form,
                subject,
                formSubject.getFormSubjectId(),
                ExaminationSubjectAuditAction.ADDED,
                null,
                category,
                reason,
                staff
        );

        return formSubject.getFormSubjectId();
    }

    // 2. Remove a subject while preserving its audit history.
    @Transactional
    public void removeSubject(
            Long formId,
            Long formSubjectId,
            String reason,
            String staffEmail) {

        validateReason(reason);

        ExaminationForm form = getEditableForm(formId);

        ExaminationFormSubject formSubject =
                formSubjectRepository.findById(formSubjectId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Examination form subject not found"
                                )
                        );

        validateSubjectBelongsToForm(formSubject, form);

        User staff = getStaff(staffEmail);

        saveAudit(
                form,
                formSubject.getSubject(),
                formSubject.getFormSubjectId(),
                ExaminationSubjectAuditAction.REMOVED,
                formSubject.getSubjectCategory(),
                null,
                reason,
                staff
        );

        formSubjectRepository.delete(formSubject);
    }

    // 3. Change a subject from Regular to Backlog or vice versa.
    @Transactional
    public void changeSubjectCategory(
            Long formId,
            Long formSubjectId,
            ExaminationSubjectCategory newCategory,
            String reason,
            String staffEmail) {

        validateReason(reason);

        if (newCategory == null) {
            throw new IllegalArgumentException(
                    "New subject category is required"
            );
        }

        ExaminationForm form = getEditableForm(formId);

        ExaminationFormSubject formSubject =
                formSubjectRepository.findById(formSubjectId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Examination form subject not found"
                                )
                        );

        validateSubjectBelongsToForm(formSubject, form);

        User staff = getStaff(staffEmail);

        ExaminationSubjectCategory oldCategory =
                formSubject.getSubjectCategory();

        if (oldCategory == newCategory) {
            throw new IllegalArgumentException(
                    "Subject already has the requested category"
            );
        }

        formSubject.setSubjectCategory(newCategory);
        formSubjectRepository.save(formSubject);

        saveAudit(
                form,
                formSubject.getSubject(),
                formSubject.getFormSubjectId(),
                ExaminationSubjectAuditAction.CATEGORY_CHANGED,
                oldCategory,
                newCategory,
                reason,
                staff
        );
    }

    // 4. Retrieve correction audit history for an examination form.
    @Transactional(readOnly = true)
    public List<ExaminationFormSubjectAuditResponseDTO> getSubjectCorrectionHistory(
            Long formId) {

        ExaminationForm form = formRepository.findById(formId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Examination form not found"
                        )
                );

        return auditRepository
                .findByExaminationFormOrderByPerformedAtDesc(form)
                .stream()
                .map(audit -> ExaminationFormSubjectAuditResponseDTO.builder()
                        .auditId(audit.getAuditId())
                        .formSubjectId(audit.getFormSubjectId())
                        .subjectId(audit.getSubject().getSubjectId())
                        .subjectName(audit.getSubject().getSubjectName())
                        .subjectCode(audit.getSubject().getSubjectCode())
                        .action(audit.getAction())
                        .oldCategory(audit.getOldCategory())
                        .newCategory(audit.getNewCategory())
                        .reason(audit.getReason())
                        .performedByEmail(audit.getPerformedBy().getEmail())
                        .performedAt(audit.getPerformedAt())
                        .build())
                .toList();
    }

    // Verify the form exists and is eligible for correction.
    private ExaminationForm getEditableForm(Long formId) {

        ExaminationForm form = formRepository.findById(formId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Examination form not found"
                        )
                );

        if (form.getStatus() != ExaminationFormStatus.SUBMITTED) {
            throw new IllegalStateException(
                    "Only submitted examination forms can be corrected"
            );
        }

        return form;
    }

    // Ensure the selected subject record belongs to the requested form.
    private void validateSubjectBelongsToForm(
            ExaminationFormSubject formSubject,
            ExaminationForm form) {

        if (!formSubject.getExaminationForm()
                .getExaminationFormId()
                .equals(form.getExaminationFormId())) {

            throw new IllegalArgumentException(
                    "Subject does not belong to this examination form"
            );
        }
    }

    // Find and validate the authenticated staff account.
    private User getStaff(String staffEmail) {

        User staff = userRepository.findByEmail(staffEmail)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Staff user not found"
                        )
                );

        if (!Boolean.TRUE.equals(staff.getActive())) {
            throw new IllegalStateException(
                    "Inactive users cannot perform examination corrections"
            );
        }

        return staff;
    }

    // Validate and normalize the mandatory correction reason.
    private void validateReason(String reason) {

        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException(
                    "Correction reason is required"
            );
        }

        if (reason.trim().length() > 1000) {
            throw new IllegalArgumentException(
                    "Correction reason cannot exceed 1000 characters"
            );
        }
    }

    // Create an immutable record of the correction.
    private void saveAudit(
            ExaminationForm form,
            Subject subject,
            Long formSubjectId,
            ExaminationSubjectAuditAction action,
            ExaminationSubjectCategory oldCategory,
            ExaminationSubjectCategory newCategory,
            String reason,
            User staff) {

        ExaminationFormSubjectAudit audit =
                ExaminationFormSubjectAudit.builder()
                        .examinationForm(form)
                        .subject(subject)
                        .formSubjectId(formSubjectId)
                        .action(action)
                        .oldCategory(oldCategory)
                        .newCategory(newCategory)
                        .reason(reason.trim())
                        .performedBy(staff)
                        .build();

        auditRepository.save(audit);
    }

    // Validate that the subject is active, belongs to the student's course,
    // and satisfies category-specific (REGULAR or BACKLOG) eligibility rules.
    private void validateSubjectEligibility(
            ExaminationForm form,
            Subject subject,
            ExaminationSubjectCategory category) {

        if (!subject.isActive()) {
            throw new IllegalArgumentException(
                    "Inactive subjects cannot be added to an examination form"
            );
        }

        ExaminationSession session = form.getExaminationSession();
        CourseEnrollment enrollment =
                getActiveSessionEnrollment(form.getStudent(), session);

        if (!Objects.equals(
                subject.getSemester().getCourse().getCourseId(),
                enrollment.getCourse().getCourseId())) {

            throw new IllegalArgumentException(
                    "Subject does not belong to the student's course"
            );
        }

        if (category == ExaminationSubjectCategory.REGULAR) {
            validateRegularSubject(session, enrollment, subject);
        } else if (category == ExaminationSubjectCategory.BACKLOG) {
            validateBacklogSubject(form.getStudent(), session, enrollment, subject);
        } else {
            throw new IllegalArgumentException(
                    "Unsupported subject category"
            );
        }
    }

    private CourseEnrollment getActiveSessionEnrollment(
            Student student,
            ExaminationSession session) {

        List<CourseEnrollment> matchingEnrollments =
                courseEnrollmentRepository
                        .findAllByStudentAndActiveTrue(student)
                        .stream()
                        .filter(enrollment ->
                                Objects.equals(
                                        enrollment.getSemester().getSemesterId(),
                                        session.getSemester().getSemesterId()
                                )
                                &&
                                Objects.equals(
                                        enrollment.getAcademicYear().getAcademicYearId(),
                                        session.getAcademicYear().getAcademicYearId()
                                )
                        )
                        .toList();

        if (matchingEnrollments.isEmpty()) {
            throw new IllegalStateException(
                    "Student has no active enrollment for this examination session"
            );
        }

        if (matchingEnrollments.size() > 1) {
            throw new IllegalStateException(
                    "Multiple active enrollments found for this examination session"
            );
        }

        return matchingEnrollments.get(0);
    }

    private void validateRegularSubject(
            ExaminationSession session,
            CourseEnrollment enrollment,
            Subject subject) {

        if (!Objects.equals(
                subject.getSemester().getSemesterId(),
                session.getSemester().getSemesterId())) {

            throw new IllegalArgumentException(
                    "Subject does not belong to the examination session semester"
            );
        }

        SemesterOffering offering = enrollment.getSemesterOffering();

        if (offering == null) {
            offering = semesterOfferingRepository
                    .findBySemesterAndAcademicYear(
                            enrollment.getSemester(),
                            enrollment.getAcademicYear()
                    )
                    .orElseThrow(() ->
                            new ResourceNotFoundException(
                                    "Semester offering not found"
                            )
                    );
        }

        if (!Objects.equals(
                offering.getSemester().getSemesterId(),
                session.getSemester().getSemesterId())
                ||
                !Objects.equals(
                        offering.getAcademicYear().getAcademicYearId(),
                        session.getAcademicYear().getAcademicYearId())) {

            throw new IllegalArgumentException(
                    "Student semester offering does not match the examination session"
            );
        }

        boolean assignedToOffering =
                semesterSubjectAssignmentRepository
                        .findBySemesterOfferingAndActiveTrue(offering)
                        .stream()
                        .anyMatch(assignment ->
                                Objects.equals(
                                        assignment.getSubject().getSubjectId(),
                                        subject.getSubjectId()
                                )
                        );

        if (!assignedToOffering) {
            throw new IllegalArgumentException(
                    "Subject is not assigned to the student's semester offering"
            );
        }
    }

    private void validateBacklogSubject(
            Student student,
            ExaminationSession session,
            CourseEnrollment enrollment,
            Subject subject) {

        if (subject.getSemester().getSemesterNumber()
                >= session.getSemester().getSemesterNumber()) {

            throw new IllegalArgumentException(
                    "Backlog subject must belong to an earlier semester than the examination session"
            );
        }

        Comparator<ExamResult> resultComparator =
                Comparator.comparing(
                        (ExamResult result) ->
                                result.getExam().getExamDate()
                )
                .thenComparing(
                        ExamResult::getPublishedAt,
                        Comparator.nullsFirst(Comparator.naturalOrder())
                )
                .thenComparing(
                        ExamResult::getResultId,
                        Comparator.nullsFirst(Comparator.naturalOrder())
                );

        ExamResult latestPublishedResult =
                examResultRepository.findByStudentAndPublishedTrue(student)
                        .stream()
                        .filter(result ->
                                Objects.equals(
                                        result.getExam().getCourse().getCourseId(),
                                        enrollment.getCourse().getCourseId()
                                )
                                &&
                                Objects.equals(
                                        result.getExam().getSubject().getSubjectId(),
                                        subject.getSubjectId()
                                )
                        )
                        .max(resultComparator)
                        .orElse(null);

        if (latestPublishedResult != null
                && latestPublishedResult.getStatus() == ResultStatus.PASS) {

            throw new IllegalArgumentException(
                    "Subject is already passed and cannot be added as a backlog"
            );
        }
    }
}
