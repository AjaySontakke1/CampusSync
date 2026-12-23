package com.campussync.controller;

import com.campussync.dto.request.ExamResultCorrectionRequestDTO;
import com.campussync.dto.response.ExamResultCorrectionRequestResponseDTO;
import com.campussync.enums.ResultCorrectionRequestStatus;
import com.campussync.service.ExamResultCorrectionRequestService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Exposes examination department APIs for registering and viewing
 * offline examination result correction requests.
 */
@RestController
@RequestMapping("/api/admin/exam-result-corrections")
@RequiredArgsConstructor
public class AdminExamResultCorrectionController {

    private final ExamResultCorrectionRequestService correctionRequestService;

    @PostMapping
    @PreAuthorize("hasAuthority('EXAM_RESULT_CORRECTION_CREATE')")
    public ResponseEntity<ExamResultCorrectionRequestResponseDTO> registerCorrectionRequest(
            @Valid @RequestBody ExamResultCorrectionRequestDTO request,
            Authentication authentication) {

        ExamResultCorrectionRequestResponseDTO response =
                correctionRequestService.registerCorrectionRequest(
                        request,
                        authentication.getName()
                );

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    @PreAuthorize("hasAuthority('EXAM_RESULT_CORRECTION_VIEW')")
    public ResponseEntity<List<ExamResultCorrectionRequestResponseDTO>> getCorrectionRequests(
            @RequestParam(required = false) ResultCorrectionRequestStatus status) {

        return ResponseEntity.ok(correctionRequestService.getCorrectionRequests(status));
    }

    @GetMapping("/{requestId}")
    @PreAuthorize("hasAuthority('EXAM_RESULT_CORRECTION_VIEW')")
    public ResponseEntity<ExamResultCorrectionRequestResponseDTO> getCorrectionRequestById(
            @PathVariable Long requestId) {

        return ResponseEntity.ok(
                correctionRequestService.getCorrectionRequestById(requestId));
    }
}
