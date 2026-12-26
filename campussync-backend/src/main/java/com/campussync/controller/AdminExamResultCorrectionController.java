package com.campussync.controller;

import com.campussync.dto.request.ExamResultCorrectionDTO;
import com.campussync.dto.response.ExamResultCorrectionHistoryResponseDTO;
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
 * Exposes examination department APIs for applying approved result corrections
 * and viewing immutable result correction history.
 */
@RestController
@RequestMapping("/api/admin/result-correction-requests")
@RequiredArgsConstructor
public class AdminExamResultCorrectionController {

    private final ExamResultCorrectionRequestService correctionService;

    @PutMapping("/{requestId}/correct")
    @PreAuthorize("hasAuthority('EXAM_RESULT_CORRECTION_MANAGE')")
    public ResponseEntity<ExamResultCorrectionHistoryResponseDTO> correctResult(
            @PathVariable Long requestId,
            @Valid @RequestBody ExamResultCorrectionDTO correctionDTO,
            Authentication authentication) {

        return ResponseEntity.ok(
                correctionService.correctPublishedResult(
                        requestId,
                        correctionDTO,
                        authentication.getName()
                )
        );
    }

    @GetMapping("/results/{resultId}/history")
    @PreAuthorize("hasAuthority('EXAM_RESULT_CORRECTION_VIEW')")
    public ResponseEntity<List<ExamResultCorrectionHistoryResponseDTO>> getCorrectionHistory(
            @PathVariable Long resultId) {

        return ResponseEntity.ok(
                correctionService.getCorrectionHistory(resultId)
        );
    }
}
