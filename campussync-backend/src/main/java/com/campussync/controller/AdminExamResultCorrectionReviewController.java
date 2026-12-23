package com.campussync.controller;

import com.campussync.dto.request.ExamResultCorrectionReviewRequestDTO;
import com.campussync.dto.response.ExamResultCorrectionRequestResponseDTO;
import com.campussync.service.ExamResultCorrectionRequestService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Exposes examination department APIs for reviewing, approving,
 * and rejecting registered examination result correction requests.
 */
@RestController
@RequestMapping("/api/admin/result-correction-requests")
@RequiredArgsConstructor
public class AdminExamResultCorrectionReviewController {

    private final ExamResultCorrectionRequestService correctionRequestService;

    @GetMapping("/pending")
    @PreAuthorize("hasAuthority('EXAM_RESULT_CORRECTION_REVIEW_VIEW')")
    public ResponseEntity<List<ExamResultCorrectionRequestResponseDTO>> getPendingRequests() {

        return ResponseEntity.ok(
                correctionRequestService.getPendingRequests()
        );
    }

    @PutMapping("/{requestId}/start-review")
    @PreAuthorize("hasAuthority('EXAM_RESULT_CORRECTION_REVIEW_MANAGE')")
    public ResponseEntity<ExamResultCorrectionRequestResponseDTO> startReview(
            @PathVariable Long requestId,
            Authentication authentication) {

        return ResponseEntity.ok(
                correctionRequestService.startReview(
                        requestId,
                        authentication.getName()
                )
        );
    }

    @PutMapping("/{requestId}/approve")
    @PreAuthorize("hasAuthority('EXAM_RESULT_CORRECTION_REVIEW_MANAGE')")
    public ResponseEntity<ExamResultCorrectionRequestResponseDTO> approveRequest(
            @PathVariable Long requestId,
            @Valid @RequestBody(required = false) ExamResultCorrectionReviewRequestDTO reviewDTO,
            Authentication authentication) {

        return ResponseEntity.ok(
                correctionRequestService.approveRequest(
                        requestId,
                        reviewDTO,
                        authentication.getName()
                )
        );
    }

    @PutMapping("/{requestId}/reject")
    @PreAuthorize("hasAuthority('EXAM_RESULT_CORRECTION_REVIEW_MANAGE')")
    public ResponseEntity<ExamResultCorrectionRequestResponseDTO> rejectRequest(
            @PathVariable Long requestId,
            @Valid @RequestBody ExamResultCorrectionReviewRequestDTO reviewDTO,
            Authentication authentication) {

        return ResponseEntity.ok(
                correctionRequestService.rejectRequest(
                        requestId,
                        reviewDTO,
                        authentication.getName()
                )
        );
    }
}
