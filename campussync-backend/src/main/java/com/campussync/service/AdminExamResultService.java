package com.campussync.service;

import com.campussync.dto.response.ExamMarksEntryResponseDTO;
import com.campussync.entity.Exam;
import com.campussync.entity.ExamResult;
import com.campussync.entity.Student;
import com.campussync.entity.User;
import com.campussync.enums.ResultWorkflowStatus;
import com.campussync.exception.ResourceNotFoundException;
import com.campussync.repository.ExamRepository;
import com.campussync.repository.ExamResultRepository;
import com.campussync.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Handles administrative review of teacher-submitted examination results:
 * inspecting pending submissions and approving or rejecting them with audit details.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class AdminExamResultService {

    private final ExamResultRepository examResultRepository;
    private final ExamRepository examRepository;
    private final UserRepository userRepository;

    /**
     * Returns all examination results currently in {@link ResultWorkflowStatus#SUBMITTED} status.
     */
    @Transactional(readOnly = true)
    public List<ExamMarksEntryResponseDTO> getPendingResults() {
        return getResultsByStatus(ResultWorkflowStatus.SUBMITTED);
    }

    /**
     * Returns submitted examination results awaiting review for the specified examination.
     */
    @Transactional(readOnly = true)
    public List<ExamMarksEntryResponseDTO> getPendingResultsByExam(Long examId) {
        return getResultsByExamAndStatus(examId, ResultWorkflowStatus.SUBMITTED);
    }

    /**
     * Returns all examination results currently in {@link ResultWorkflowStatus#APPROVED} status.
     */
    @Transactional(readOnly = true)
    public List<ExamMarksEntryResponseDTO> getApprovedResults() {
        return getResultsByStatus(ResultWorkflowStatus.APPROVED);
    }

    /**
     * Returns approved examination results awaiting publication for the specified examination.
     */
    @Transactional(readOnly = true)
    public List<ExamMarksEntryResponseDTO> getApprovedResultsByExam(Long examId) {
        return getResultsByExamAndStatus(examId, ResultWorkflowStatus.APPROVED);
    }

    /**
     * Approves a {@link ResultWorkflowStatus#SUBMITTED} examination result without publishing it.
     */
    public ExamMarksEntryResponseDTO approveResult(
            Long resultId,
            String adminEmail) {

        return applyReviewDecision(
                resultId,
                ResultWorkflowStatus.APPROVED,
                null,
                adminEmail
        );
    }

    /**
     * Rejects a {@link ResultWorkflowStatus#SUBMITTED} examination result with a mandatory reason.
     */
    public ExamMarksEntryResponseDTO rejectResult(
            Long resultId,
            String reason,
            String adminEmail) {

        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("Rejection reason is required");
        }

        String normalizedReason = reason.trim();
        if (normalizedReason.length() > 1000) {
            throw new IllegalArgumentException(
                    "Rejection reason cannot exceed 1000 characters");
        }

        return applyReviewDecision(
                resultId,
                ResultWorkflowStatus.REJECTED,
                normalizedReason,
                adminEmail
        );
    }

    /**
     * Publishes one {@link ResultWorkflowStatus#APPROVED} examination result.
     */
    public ExamMarksEntryResponseDTO publishResult(
            Long resultId,
            String adminEmail) {

        findActiveAdmin(adminEmail);

        ExamResult result = examResultRepository.findById(resultId)
                .orElseThrow(() -> new ResourceNotFoundException("Examination result not found"));

        if (result.getWorkflowStatus() != ResultWorkflowStatus.APPROVED) {
            throw new IllegalStateException("Only APPROVED results can be published");
        }

        markResultPublished(result, LocalDateTime.now());
        return mapToResponse(examResultRepository.save(result));
    }

    /**
     * Publishes all {@link ResultWorkflowStatus#APPROVED} results for the given examination.
     */
    public List<ExamMarksEntryResponseDTO> publishAllApprovedResults(
            Long examId,
            String adminEmail) {

        findActiveAdmin(adminEmail);

        Exam exam = examRepository.findById(examId)
                .orElseThrow(() -> new ResourceNotFoundException("Examination not found"));

        List<ExamResult> results = examResultRepository
                .findByExamAndWorkflowStatus(exam, ResultWorkflowStatus.APPROVED);

        if (results.isEmpty()) {
            throw new IllegalStateException("No approved results available for publication");
        }

        LocalDateTime publishedAt = LocalDateTime.now();
        for (ExamResult result : results) {
            markResultPublished(result, publishedAt);
        }

        return examResultRepository.saveAll(results)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    private List<ExamMarksEntryResponseDTO> getResultsByStatus(ResultWorkflowStatus status) {
        return examResultRepository
                .findByWorkflowStatusOrderBySubmittedAtAsc(status)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    private List<ExamMarksEntryResponseDTO> getResultsByExamAndStatus(
            Long examId,
            ResultWorkflowStatus status) {

        Exam exam = examRepository.findById(examId)
                .orElseThrow(() -> new ResourceNotFoundException("Examination not found"));

        return examResultRepository
                .findByExamAndWorkflowStatusOrderBySubmittedAtAsc(exam, status)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    private void markResultPublished(ExamResult result, LocalDateTime publishedAt) {
        result.setWorkflowStatus(ResultWorkflowStatus.PUBLISHED);
        result.setPublished(true);
        result.setPublishedAt(publishedAt);
    }

    private ExamMarksEntryResponseDTO applyReviewDecision(
            Long resultId,
            ResultWorkflowStatus targetStatus,
            String rejectionReason,
            String adminEmail) {

        User admin = findActiveAdmin(adminEmail);

        ExamResult result = examResultRepository.findById(resultId)
                .orElseThrow(() -> new ResourceNotFoundException("Examination result not found"));

        if (result.getWorkflowStatus() != ResultWorkflowStatus.SUBMITTED) {
            throw new IllegalStateException(
                    "Only SUBMITTED examination results can be reviewed");
        }

        result.setWorkflowStatus(targetStatus);
        result.setReviewedBy(admin);
        result.setReviewedAt(LocalDateTime.now());
        result.setRejectionReason(rejectionReason);

        return mapToResponse(examResultRepository.save(result));
    }

    private User findActiveAdmin(String email) {

        User admin = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Admin user not found"));

        if (!Boolean.TRUE.equals(admin.getActive())) {
            throw new IllegalStateException(
                    "Inactive users cannot review examination results");
        }

        return admin;
    }

    private ExamMarksEntryResponseDTO mapToResponse(ExamResult result) {

        Exam exam = result.getExam();
        Student student = result.getStudent();

        String studentName = (student.getUser() != null)
                ? (student.getUser().getFirstName() + " " + student.getUser().getLastName()).trim()
                : null;

        return ExamMarksEntryResponseDTO.builder()
                .resultId(result.getResultId())
                .examId(exam.getExamId())
                .examTitle(exam.getTitle())
                .subjectName(exam.getSubject().getSubjectName())
                .subjectCode(exam.getSubject().getSubjectCode())
                .studentId(student.getStudentId())
                .rollNumber(student.getRollNumber())
                .studentName(studentName)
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
