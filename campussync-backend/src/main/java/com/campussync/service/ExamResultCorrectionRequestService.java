package com.campussync.service;

import com.campussync.dto.request.ExamResultCorrectionDTO;
import com.campussync.dto.request.ExamResultCorrectionRequestDTO;
import com.campussync.dto.request.ExamResultCorrectionReviewRequestDTO;
import com.campussync.dto.response.ExamResultCorrectionHistoryResponseDTO;
import com.campussync.dto.response.ExamResultCorrectionRequestResponseDTO;
import com.campussync.entity.Exam;
import com.campussync.entity.ExamResult;
import com.campussync.entity.ExamResultCorrectionHistory;
import com.campussync.entity.ExamResultCorrectionRequest;
import com.campussync.entity.Student;
import com.campussync.entity.User;
import com.campussync.enums.ResultCorrectionRequestStatus;
import com.campussync.enums.ResultWorkflowStatus;
import com.campussync.exception.ResourceNotFoundException;
import com.campussync.repository.ExamResultCorrectionHistoryRepository;
import com.campussync.repository.ExamResultCorrectionRequestRepository;
import com.campussync.repository.ExamResultRepository;
import com.campussync.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Handles registration of offline examination result correction requests
 * submitted by students to the examination department.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class ExamResultCorrectionRequestService {

    private final ExamResultCorrectionRequestRepository correctionRequestRepository;
    private final ExamResultCorrectionHistoryRepository historyRepository;
    private final ExamResultRepository examResultRepository;
    private final UserRepository userRepository;
    private final TeacherExamResultService teacherExamResultService;

    /**
     * Registers a new offline result correction request for a published examination result.
     */
    public ExamResultCorrectionRequestResponseDTO registerCorrectionRequest(
            ExamResultCorrectionRequestDTO requestDTO,
            String staffEmail) {

        ExamResult examResult = examResultRepository.findById(requestDTO.getExamResultId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Examination result not found"));

        if (!examResult.isPublished()
                || examResult.getWorkflowStatus() != ResultWorkflowStatus.PUBLISHED) {
            throw new IllegalStateException(
                    "Correction requests can only be registered for published examination results");
        }

        Student student = examResult.getStudent();
        if (student == null) {
            throw new IllegalStateException("Examination result is not linked to a student");
        }

        User staff = findActiveStaff(staffEmail);

        String applicationNumber = requestDTO.getPhysicalApplicationNumber().trim();
        if (correctionRequestRepository.existsByPhysicalApplicationNumber(applicationNumber)) {
            throw new IllegalStateException(
                    "A correction request with this physical application number already exists");
        }

        ExamResultCorrectionRequest correctionRequest = ExamResultCorrectionRequest.builder()
                .requestNumber(generateUniqueRequestNumber())
                .examResult(examResult)
                .student(student)
                .description(requestDTO.getDescription().trim())
                .physicalApplicationNumber(applicationNumber)
                .receivedDate(LocalDate.now())
                .registeredBy(staff)
                .status(ResultCorrectionRequestStatus.PENDING)
                .build();

        return mapToResponse(correctionRequestRepository.save(correctionRequest));
    }

    /**
     * Returns all registered result correction requests, optionally filtered by status.
     */
    @Transactional(readOnly = true)
    public List<ExamResultCorrectionRequestResponseDTO> getCorrectionRequests(
            ResultCorrectionRequestStatus status) {

        List<ExamResultCorrectionRequest> requests = (status == null)
                ? correctionRequestRepository.findAllByOrderByCreatedAtDesc()
                : correctionRequestRepository.findByStatusOrderByCreatedAtDesc(status);

        return requests.stream()
                .map(this::mapToResponse)
                .toList();
    }

    /**
     * Returns one registered result correction request by ID.
     */
    @Transactional(readOnly = true)
    public ExamResultCorrectionRequestResponseDTO getCorrectionRequestById(Long requestId) {

        ExamResultCorrectionRequest request = findRequestOrThrow(requestId);
        return mapToResponse(request);
    }

    /**
     * Returns correction requests awaiting review or final decision in FIFO order.
     */
    @Transactional(readOnly = true)
    public List<ExamResultCorrectionRequestResponseDTO> getPendingRequests() {

        List<ExamResultCorrectionRequest> requests =
                correctionRequestRepository.findByStatusInOrderByCreatedAtAsc(
                        List.of(
                                ResultCorrectionRequestStatus.PENDING,
                                ResultCorrectionRequestStatus.UNDER_REVIEW
                        )
                );

        return requests.stream()
                .map(this::mapToResponse)
                .toList();
    }

    /**
     * Moves a PENDING correction request into UNDER_REVIEW status.
     */
    public ExamResultCorrectionRequestResponseDTO startReview(
            Long requestId,
            String reviewerEmail) {

        return updateReviewStatus(
                requestId,
                ResultCorrectionRequestStatus.PENDING,
                ResultCorrectionRequestStatus.UNDER_REVIEW,
                null,
                reviewerEmail
        );
    }

    /**
     * Approves an UNDER_REVIEW correction request without modifying published marks.
     */
    public ExamResultCorrectionRequestResponseDTO approveRequest(
            Long requestId,
            ExamResultCorrectionReviewRequestDTO reviewDTO,
            String reviewerEmail) {

        String remarks = (reviewDTO != null) ? reviewDTO.getReviewRemarks() : null;
        return updateReviewStatus(
                requestId,
                ResultCorrectionRequestStatus.UNDER_REVIEW,
                ResultCorrectionRequestStatus.APPROVED,
                remarks,
                reviewerEmail
        );
    }

    /**
     * Rejects an UNDER_REVIEW correction request with mandatory explanation remarks.
     */
    public ExamResultCorrectionRequestResponseDTO rejectRequest(
            Long requestId,
            ExamResultCorrectionReviewRequestDTO reviewDTO,
            String reviewerEmail) {

        String remarks = (reviewDTO != null) ? reviewDTO.getReviewRemarks() : null;
        if (remarks == null || remarks.isBlank()) {
            throw new IllegalArgumentException(
                    "Review remarks are required when rejecting a correction request");
        }

        return updateReviewStatus(
                requestId,
                ResultCorrectionRequestStatus.UNDER_REVIEW,
                ResultCorrectionRequestStatus.REJECTED,
                remarks,
                reviewerEmail
        );
    }

    /**
     * Corrects a published examination result for an APPROVED request,
     * preserves previous values in append-only history, and marks the request CORRECTED.
     */
    public ExamResultCorrectionHistoryResponseDTO correctPublishedResult(
            Long requestId,
            ExamResultCorrectionDTO correctionDTO,
            String staffEmail) {

        if (correctionDTO == null) {
            throw new IllegalArgumentException("Correction details are required");
        }

        User staff = findActiveStaff(staffEmail);
        ExamResultCorrectionRequest request = findRequestOrThrow(requestId);

        if (request.getStatus() != ResultCorrectionRequestStatus.APPROVED) {
            throw new IllegalStateException(
                    "Only approved correction requests can be corrected");
        }

        ExamResult result = request.getExamResult();
        if (!result.isPublished()
                || result.getWorkflowStatus() != ResultWorkflowStatus.PUBLISHED) {
            throw new IllegalStateException(
                    "Only published results can be corrected");
        }

        if (correctionDTO.getCorrectionReason() == null
                || correctionDTO.getCorrectionReason().isBlank()) {
            throw new IllegalArgumentException("Correction reason is required");
        }

        String reason = correctionDTO.getCorrectionReason().trim();
        if (reason.length() > 1000) {
            throw new IllegalArgumentException(
                    "Correction reason cannot exceed 1000 characters");
        }

        TeacherExamResultService.MarksEvaluation evaluation =
                teacherExamResultService.evaluateCorrectedMarks(
                        correctionDTO.getNewMarks(),
                        result.getMaxMarks()
                );

        ExamResultCorrectionHistory history =
                ExamResultCorrectionHistory.builder()
                        .examResult(result)
                        .correctionRequest(request)
                        .oldMarks(result.getMarksObtained())
                        .newMarks(evaluation.marksObtained())
                        .oldGrade(result.getGrade())
                        .newGrade(evaluation.grade())
                        .oldStatus(result.getStatus() != null ? result.getStatus().name() : null)
                        .newStatus(evaluation.status().name())
                        .correctionReason(reason)
                        .correctedBy(staff)
                        .build();

        result.setMarksObtained(evaluation.marksObtained());
        result.setGrade(evaluation.grade());
        result.setStatus(evaluation.status());

        request.setStatus(ResultCorrectionRequestStatus.CORRECTED);

        ExamResultCorrectionHistory savedHistory = historyRepository.save(history);
        examResultRepository.save(result);
        correctionRequestRepository.save(request);

        return mapToHistoryResponse(savedHistory);
    }

    /**
     * Returns append-only correction history for an examination result, newest first.
     */
    @Transactional(readOnly = true)
    public List<ExamResultCorrectionHistoryResponseDTO> getCorrectionHistory(Long resultId) {

        ExamResult result = examResultRepository.findById(resultId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Examination result not found"));

        return historyRepository
                .findByExamResultOrderByCorrectedAtDesc(result)
                .stream()
                .map(this::mapToHistoryResponse)
                .toList();
    }

    private ExamResultCorrectionRequestResponseDTO updateReviewStatus(
            Long requestId,
            ResultCorrectionRequestStatus expectedCurrentStatus,
            ResultCorrectionRequestStatus targetStatus,
            String reviewRemarks,
            String reviewerEmail) {

        User reviewer = findActiveStaff(reviewerEmail);
        ExamResultCorrectionRequest request = findRequestOrThrow(requestId);

        if (request.getStatus() != expectedCurrentStatus) {
            throw new IllegalStateException(
                    "Only " + expectedCurrentStatus + " correction requests can transition to "
                            + targetStatus);
        }

        request.setStatus(targetStatus);
        request.setReviewedBy(reviewer);
        request.setReviewedAt(LocalDateTime.now());
        if (targetStatus != ResultCorrectionRequestStatus.UNDER_REVIEW) {
            request.setReviewRemarks(normalizeOptionalRemarks(reviewRemarks));
        }

        return mapToResponse(correctionRequestRepository.save(request));
    }

    private String normalizeOptionalRemarks(String remarks) {
        if (remarks == null || remarks.isBlank()) {
            return null;
        }

        String trimmed = remarks.trim();
        if (trimmed.length() > 1000) {
            throw new IllegalArgumentException(
                    "Review remarks cannot exceed 1000 characters");
        }
        return trimmed;
    }

    private ExamResultCorrectionRequest findRequestOrThrow(Long requestId) {
        return correctionRequestRepository.findById(requestId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Result correction request not found"));
    }

    private User findActiveStaff(String email) {
        User staff = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Staff user not found"));

        if (!Boolean.TRUE.equals(staff.getActive())) {
            throw new IllegalStateException(
                    "Inactive users cannot register result correction requests");
        }

        return staff;
    }

    private String generateUniqueRequestNumber() {
        String requestNumber;
        do {
            requestNumber = "RCR-" + UUID.randomUUID()
                    .toString()
                    .substring(0, 8)
                    .toUpperCase();
        } while (correctionRequestRepository.findByRequestNumber(requestNumber).isPresent());

        return requestNumber;
    }

    private ExamResultCorrectionRequestResponseDTO mapToResponse(
            ExamResultCorrectionRequest request) {

        ExamResult examResult = request.getExamResult();
        Exam exam = examResult.getExam();
        Student student = request.getStudent();

        return ExamResultCorrectionRequestResponseDTO.builder()
                .requestId(request.getRequestId())
                .requestNumber(request.getRequestNumber())
                .examResultId(examResult.getResultId())
                .studentId(student.getStudentId())
                .studentName(formatFullName(student.getUser()))
                .rollNumber(student.getRollNumber())
                .examTitle(exam.getTitle())
                .subjectName(exam.getSubject().getSubjectName())
                .description(request.getDescription())
                .physicalApplicationNumber(request.getPhysicalApplicationNumber())
                .receivedDate(request.getReceivedDate())
                .status(request.getStatus())
                .registeredBy(formatFullName(request.getRegisteredBy()))
                .createdAt(request.getCreatedAt())
                .reviewRemarks(request.getReviewRemarks())
                .reviewedBy(formatFullName(request.getReviewedBy()))
                .reviewedAt(request.getReviewedAt())
                .build();
    }

    private ExamResultCorrectionHistoryResponseDTO mapToHistoryResponse(
            ExamResultCorrectionHistory history) {

        return ExamResultCorrectionHistoryResponseDTO.builder()
                .historyId(history.getHistoryId())
                .examResultId(history.getExamResult().getResultId())
                .correctionRequestId(history.getCorrectionRequest().getRequestId())
                .oldMarks(history.getOldMarks())
                .newMarks(history.getNewMarks())
                .maxMarks(history.getExamResult().getMaxMarks())
                .oldGrade(history.getOldGrade())
                .newGrade(history.getNewGrade())
                .oldStatus(history.getOldStatus())
                .newStatus(history.getNewStatus())
                .correctionReason(history.getCorrectionReason())
                .correctedBy(formatFullName(history.getCorrectedBy()))
                .correctedAt(history.getCorrectedAt())
                .build();
    }

    private String formatFullName(User user) {
        if (user == null) {
            return null;
        }
        return (user.getFirstName() + " " + user.getLastName()).trim();
    }
}
