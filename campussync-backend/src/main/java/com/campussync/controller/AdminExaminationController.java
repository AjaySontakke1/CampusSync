package com.campussync.controller;

import com.campussync.dto.request.AddExaminationFormSubjectRequestDTO;
import com.campussync.dto.request.ChangeExaminationSubjectCategoryDTO;
import com.campussync.dto.request.ExamScheduleRequestDTO;
import com.campussync.dto.request.ExaminationFormReviewDTO;
import com.campussync.dto.request.ExaminationSessionExtensionRequestDTO;
import com.campussync.dto.request.ExaminationSessionRequestDTO;
import com.campussync.dto.request.ExaminationSubjectCorrectionReasonDTO;
import com.campussync.dto.response.ExamScheduleResponseDTO;
import com.campussync.dto.response.ExaminationFormReviewResponseDTO;
import com.campussync.dto.response.ExaminationFormSubjectAuditResponseDTO;
import com.campussync.dto.response.ExaminationFormSubjectResponseDTO;
import com.campussync.dto.response.ExaminationSessionExtensionResponseDTO;
import com.campussync.dto.response.ExaminationSessionResponseDTO;
import com.campussync.enums.ExaminationFormStatus;
import com.campussync.service.ExaminationFormService;
import com.campussync.service.ExaminationScheduleService;
import com.campussync.service.ExaminationSessionService;
import com.campussync.service.ExaminationSubjectCorrectionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/examinations")
@RequiredArgsConstructor
public class AdminExaminationController {

    private final ExaminationSessionService sessionService;
    private final ExaminationFormService examinationFormService;
    private final ExaminationSubjectCorrectionService subjectCorrectionService;
    private final ExaminationScheduleService scheduleService;

    @PostMapping("/sessions")
    @PreAuthorize("hasAuthority('EXAM_SESSION_MANAGE')")
    public ResponseEntity<ExaminationSessionResponseDTO> createSession(
            @Valid @RequestBody ExaminationSessionRequestDTO request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(sessionService.createSession(request));
    }

    @GetMapping("/sessions")
    @PreAuthorize("hasAuthority('EXAM_SESSION_VIEW')")
    public ResponseEntity<List<ExaminationSessionResponseDTO>> getSessions() {

        return ResponseEntity.ok(
                sessionService.getAllSessions());
    }

    @PutMapping("/sessions/{id}/open")
    @PreAuthorize("hasAuthority('EXAM_SESSION_MANAGE')")
    public ResponseEntity<ExaminationSessionResponseDTO> openSession(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                sessionService.openSession(id));
    }

    @PutMapping("/sessions/{id}/close")
    @PreAuthorize("hasAuthority('EXAM_SESSION_MANAGE')")
    public ResponseEntity<ExaminationSessionResponseDTO> closeSession(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                sessionService.closeSession(id));
    }

    @PutMapping("/sessions/{id}/complete")
    @PreAuthorize("hasAuthority('EXAM_SESSION_MANAGE')")
    public ResponseEntity<ExaminationSessionResponseDTO> completeSession(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                sessionService.completeSession(id));
    }

    @PostMapping("/sessions/{sessionId}/extensions")
    @PreAuthorize("hasAuthority('EXAM_SESSION_MANAGE')")
    public ResponseEntity<ExaminationSessionExtensionResponseDTO>
            extendRegistration(
                    @PathVariable Long sessionId,
                    @Valid @RequestBody
                    ExaminationSessionExtensionRequestDTO request,
                    Authentication authentication) {

        ExaminationSessionExtensionResponseDTO response =
                sessionService.extendRegistration(
                        sessionId,
                        request.getNewEndDate(),
                        request.getReason(),
                        authentication.getName()
                );

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/sessions/{sessionId}/extensions")
    @PreAuthorize("hasAuthority('EXAM_SESSION_VIEW')")
    public ResponseEntity<List<ExaminationSessionExtensionResponseDTO>>
            getExtensionHistory(@PathVariable Long sessionId) {

        return ResponseEntity.ok(
                sessionService.getExtensionHistory(sessionId)
        );
    }

    @GetMapping("/sessions/{sessionId}/forms")
    @PreAuthorize("hasAuthority('EXAM_FORM_VIEW')")
    public ResponseEntity<List<ExaminationFormReviewResponseDTO>> getFormsBySession(
            @PathVariable Long sessionId,
            @RequestParam(required = false) ExaminationFormStatus status) {

        return ResponseEntity.ok(
                examinationFormService.getFormsBySession(sessionId, status)
        );
    }

    @PutMapping("/forms/{formId}/review")
    @PreAuthorize("hasAuthority('EXAM_FORM_REVIEW')")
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

    @GetMapping("/forms/{formId}/subjects")
    @PreAuthorize("hasAuthority('EXAM_FORM_VIEW')")
    public ResponseEntity<List<ExaminationFormSubjectResponseDTO>>
            getExaminationFormSubjects(
                    @PathVariable Long formId) {

        return ResponseEntity.ok(
                examinationFormService.getSavedSubjects(formId)
        );
    }

    @PostMapping("/forms/{formId}/subjects")
    @PreAuthorize("hasAuthority('EXAM_SUBJECT_CORRECT')")
    public ResponseEntity<Long> addSubject(
            @PathVariable Long formId,
            @Valid @RequestBody AddExaminationFormSubjectRequestDTO request,
            Authentication authentication) {

        Long formSubjectId = subjectCorrectionService.addSubject(
                formId,
                request.getSubjectId(),
                request.getSubjectCategory(),
                request.getReason(),
                authentication.getName()
        );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(formSubjectId);
    }

    @DeleteMapping("/forms/{formId}/subjects/{formSubjectId}")
    @PreAuthorize("hasAuthority('EXAM_SUBJECT_CORRECT')")
    public ResponseEntity<Void> removeSubject(
            @PathVariable Long formId,
            @PathVariable Long formSubjectId,
            @Valid @RequestBody ExaminationSubjectCorrectionReasonDTO request,
            Authentication authentication) {

        subjectCorrectionService.removeSubject(
                formId,
                formSubjectId,
                request.getReason(),
                authentication.getName()
        );

        return ResponseEntity.noContent().build();
    }

    @PutMapping("/forms/{formId}/subjects/{formSubjectId}")
    @PreAuthorize("hasAuthority('EXAM_SUBJECT_CORRECT')")
    public ResponseEntity<Void> changeSubjectCategory(
            @PathVariable Long formId,
            @PathVariable Long formSubjectId,
            @Valid @RequestBody ChangeExaminationSubjectCategoryDTO request,
            Authentication authentication) {

        subjectCorrectionService.changeSubjectCategory(
                formId,
                formSubjectId,
                request.getSubjectCategory(),
                request.getReason(),
                authentication.getName()
        );

        return ResponseEntity.noContent().build();
    }

    @GetMapping("/forms/{formId}/subject-history")
    @PreAuthorize("hasAuthority('EXAM_SUBJECT_HISTORY_VIEW')")
    public ResponseEntity<List<ExaminationFormSubjectAuditResponseDTO>>
            getSubjectCorrectionHistory(@PathVariable Long formId) {

        return ResponseEntity.ok(
                subjectCorrectionService.getSubjectCorrectionHistory(formId)
        );
    }

    @PostMapping("/schedules")
    @PreAuthorize("hasAuthority('EXAM_SESSION_MANAGE')")
    public ResponseEntity<ExamScheduleResponseDTO> createExamSchedule(
            @Valid @RequestBody ExamScheduleRequestDTO request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(scheduleService.createExam(request));
    }

    @PutMapping("/schedules/{examId}")
    @PreAuthorize("hasAuthority('EXAM_SESSION_MANAGE')")
    public ResponseEntity<ExamScheduleResponseDTO> updateExamSchedule(
            @PathVariable Long examId,
            @Valid @RequestBody ExamScheduleRequestDTO request) {

        return ResponseEntity.ok(
                scheduleService.updateExam(examId, request)
        );
    }

    @DeleteMapping("/schedules/{examId}")
    @PreAuthorize("hasAuthority('EXAM_SESSION_MANAGE')")
    public ResponseEntity<Void> cancelExamSchedule(
            @PathVariable Long examId) {

        scheduleService.cancelExam(examId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/schedules")
    @PreAuthorize("hasAuthority('EXAM_SESSION_VIEW')")
    public ResponseEntity<List<ExamScheduleResponseDTO>> getAllExamSchedules() {

        return ResponseEntity.ok(scheduleService.getAllExams());
    }

    @GetMapping("/sessions/{sessionId}/schedules")
    @PreAuthorize("hasAuthority('EXAM_SESSION_VIEW')")
    public ResponseEntity<List<ExamScheduleResponseDTO>> getSchedulesBySession(
            @PathVariable Long sessionId) {

        return ResponseEntity.ok(
                scheduleService.getExamsBySession(sessionId)
        );
    }
}
