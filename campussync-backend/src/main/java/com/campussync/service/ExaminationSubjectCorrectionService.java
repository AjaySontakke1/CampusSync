package com.campussync.service;

import com.campussync.entity.*;
import com.campussync.enums.ExaminationFormStatus;
import com.campussync.enums.ExaminationSubjectAuditAction;
import com.campussync.enums.ExaminationSubjectCategory;
import com.campussync.exception.ResourceNotFoundException;
import com.campussync.repository.*;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ExaminationSubjectCorrectionService {

    private final ExaminationFormRepository formRepository;
    private final ExaminationFormSubjectRepository formSubjectRepository;
    private final ExaminationFormSubjectAuditRepository auditRepository;
    private final SubjectRepository subjectRepository;
    private final UserRepository userRepository;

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

    // Find the authenticated staff account.
    private User getStaff(String staffEmail) {

        return userRepository.findByEmail(staffEmail)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Staff user not found"
                        )
                );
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
}
