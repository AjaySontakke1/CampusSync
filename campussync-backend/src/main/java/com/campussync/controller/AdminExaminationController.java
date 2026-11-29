package com.campussync.controller;

import com.campussync.dto.request.ExaminationFormReviewDTO;
import com.campussync.dto.request.ExaminationSessionRequestDTO;
import com.campussync.dto.response.ExaminationFormReviewResponseDTO;
import com.campussync.dto.response.ExaminationSessionResponseDTO;
import com.campussync.enums.ExaminationFormStatus;
import com.campussync.service.ExaminationFormService;
import com.campussync.service.ExaminationSessionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/examinations")
@RequiredArgsConstructor
public class AdminExaminationController {

    private final ExaminationSessionService sessionService;
    private final ExaminationFormService examinationFormService;

    @PostMapping("/sessions")
    public ResponseEntity<ExaminationSessionResponseDTO> createSession(
            @Valid @RequestBody ExaminationSessionRequestDTO request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(sessionService.createSession(request));
    }

    @GetMapping("/sessions")
    public ResponseEntity<List<ExaminationSessionResponseDTO>> getSessions() {

        return ResponseEntity.ok(
                sessionService.getAllSessions());
    }

    @PutMapping("/sessions/{id}/open")
    public ResponseEntity<ExaminationSessionResponseDTO> openSession(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                sessionService.openSession(id));
    }

    @PutMapping("/sessions/{id}/close")
    public ResponseEntity<ExaminationSessionResponseDTO> closeSession(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                sessionService.closeSession(id));
    }

    @PutMapping("/sessions/{id}/complete")
    public ResponseEntity<ExaminationSessionResponseDTO> completeSession(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                sessionService.completeSession(id));
    }

    @GetMapping("/sessions/{sessionId}/forms")
    public ResponseEntity<List<ExaminationFormReviewResponseDTO>> getFormsBySession(
            @PathVariable Long sessionId,
            @RequestParam(required = false) ExaminationFormStatus status) {

        return ResponseEntity.ok(
                examinationFormService.getFormsBySession(sessionId, status)
        );
    }

    @PutMapping("/forms/{formId}/review")
    public ResponseEntity<ExaminationFormReviewResponseDTO> reviewForm(
            @PathVariable Long formId,
            @Valid @RequestBody ExaminationFormReviewDTO request,
            Authentication authentication) {

        return ResponseEntity.ok(
                examinationFormService.reviewForm(
                        formId,
                        request,
                        authentication.getName()
                )
        );
    }
}
