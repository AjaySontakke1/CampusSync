package com.campussync.controller;

import com.campussync.dto.request.ExamResultRejectionRequestDTO;
import com.campussync.dto.response.ExamMarksEntryResponseDTO;
import com.campussync.service.AdminExamResultService;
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

@RestController
@RequestMapping("/api/admin/exam-results")
@RequiredArgsConstructor
public class AdminExamResultController {

    private final AdminExamResultService adminExamResultService;

    @GetMapping("/pending")
    @PreAuthorize("hasAuthority('EXAM_RESULT_REVIEW_VIEW')")
    public ResponseEntity<List<ExamMarksEntryResponseDTO>> getPendingResults() {

        return ResponseEntity.ok(adminExamResultService.getPendingResults());
    }

    @GetMapping("/exams/{examId}")
    @PreAuthorize("hasAuthority('EXAM_RESULT_REVIEW_VIEW')")
    public ResponseEntity<List<ExamMarksEntryResponseDTO>> getPendingResultsByExam(
            @PathVariable Long examId) {

        return ResponseEntity.ok(adminExamResultService.getPendingResultsByExam(examId));
    }

    @PutMapping("/{resultId}/approve")
    @PreAuthorize("hasAuthority('EXAM_RESULT_REVIEW_APPROVE')")
    public ResponseEntity<ExamMarksEntryResponseDTO> approveResult(
            @PathVariable Long resultId,
            Authentication authentication) {

        return ResponseEntity.ok(
                adminExamResultService.approveResult(resultId, authentication.getName())
        );
    }

    @PutMapping("/{resultId}/reject")
    @PreAuthorize("hasAuthority('EXAM_RESULT_REVIEW_REJECT')")
    public ResponseEntity<ExamMarksEntryResponseDTO> rejectResult(
            @PathVariable Long resultId,
            @Valid @RequestBody ExamResultRejectionRequestDTO request,
            Authentication authentication) {

        return ResponseEntity.ok(
                adminExamResultService.rejectResult(
                        resultId,
                        request.getReason(),
                        authentication.getName()
                )
        );
    }

    @GetMapping("/approved")
    @PreAuthorize("hasAuthority('EXAM_RESULT_PUBLISH_VIEW')")
    public ResponseEntity<List<ExamMarksEntryResponseDTO>> getApprovedResults() {

        return ResponseEntity.ok(adminExamResultService.getApprovedResults());
    }

    @GetMapping("/exams/{examId}/approved")
    @PreAuthorize("hasAuthority('EXAM_RESULT_PUBLISH_VIEW')")
    public ResponseEntity<List<ExamMarksEntryResponseDTO>> getApprovedResultsByExam(
            @PathVariable Long examId) {

        return ResponseEntity.ok(adminExamResultService.getApprovedResultsByExam(examId));
    }

    @PutMapping("/{resultId}/publish")
    @PreAuthorize("hasAuthority('EXAM_RESULT_PUBLISH')")
    public ResponseEntity<ExamMarksEntryResponseDTO> publishResult(
            @PathVariable Long resultId,
            Authentication authentication) {

        return ResponseEntity.ok(
                adminExamResultService.publishResult(resultId, authentication.getName())
        );
    }

    @PutMapping("/exams/{examId}/publish")
    @PreAuthorize("hasAuthority('EXAM_RESULT_PUBLISH')")
    public ResponseEntity<List<ExamMarksEntryResponseDTO>> publishAllResults(
            @PathVariable Long examId,
            Authentication authentication) {

        return ResponseEntity.ok(
                adminExamResultService.publishAllApprovedResults(
                        examId,
                        authentication.getName()
                )
        );
    }
}
