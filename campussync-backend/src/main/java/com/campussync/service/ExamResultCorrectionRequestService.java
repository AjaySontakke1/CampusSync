package com.campussync.service;

import com.campussync.dto.request.ExamResultCorrectionRequestDTO;
import com.campussync.dto.response.ExamResultCorrectionRequestResponseDTO;
import com.campussync.entity.Exam;
import com.campussync.entity.ExamResult;
import com.campussync.entity.ExamResultCorrectionRequest;
import com.campussync.entity.Student;
import com.campussync.entity.User;
import com.campussync.enums.ResultCorrectionRequestStatus;
import com.campussync.enums.ResultWorkflowStatus;
import com.campussync.exception.ResourceNotFoundException;
import com.campussync.repository.ExamResultCorrectionRequestRepository;
import com.campussync.repository.ExamResultRepository;
import com.campussync.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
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
    private final ExamResultRepository examResultRepository;
    private final UserRepository userRepository;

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

        ExamResultCorrectionRequest request = correctionRequestRepository.findById(requestId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Result correction request not found"));

        return mapToResponse(request);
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

    private String formatFullName(User user) {
        if (user == null) {
            return null;
        }
        return (user.getFirstName() + " " + user.getLastName()).trim();
    }
}
