package com.campussync.controller;

import com.campussync.dto.AnnouncementResponseDTO;
import com.campussync.dto.AssignmentProgressDTO;
import com.campussync.dto.AttendanceResponseDTO;
import com.campussync.dto.ExamResultResponseDTO;
import com.campussync.dto.FeeResponseDTO;
import com.campussync.dto.request.ExamPaymentInitiationRequestDTO;
import com.campussync.dto.request.ExaminationFormRequestDTO;
import com.campussync.dto.request.FeeConcessionRequestDTO;
import com.campussync.dto.request.StudentAssignmentSubmissionRequestDTO;
import com.campussync.dto.request.StudentLeaveRequestDTO;
import com.campussync.dto.response.ExamFeeBreakdownResponseDTO;
import com.campussync.dto.response.ExamPaymentHistoryResponseDTO;
import com.campussync.dto.response.ExamPaymentResponseDTO;
import com.campussync.dto.response.ExamScheduleResponseDTO;
import com.campussync.dto.response.ExaminationFormResponseDTO;
import com.campussync.dto.response.ExaminationFormSubjectResponseDTO;
import com.campussync.dto.response.ExaminationSessionResponseDTO;
import com.campussync.dto.response.ExaminationSubjectPreviewDTO;
import com.campussync.dto.response.FeeConcessionResponseDTO;
import com.campussync.dto.response.HallTicketResponseDTO;
import com.campussync.dto.response.ExamFeeEligibilityResponseDTO;
import com.campussync.dto.response.StudentAssignmentSubmissionResponseDTO;
import com.campussync.dto.response.StudentFeeDetailsResponseDTO;
import com.campussync.dto.response.StudentProfileResponseDTO;
import com.campussync.dto.response.TuitionPaymentDetailsResponseDTO;
import com.campussync.dto.response.TuitionPaymentReceiptResponseDTO;
import com.campussync.dto.response.TuitionPaymentResponseDTO;
import com.campussync.dto.LectureNoteResponseDTO;
import com.campussync.dto.LeaveRequestResponseDTO;
import com.campussync.dto.TimetableResponseDTO;
import com.campussync.service.ExamFeeCalculationService;
import com.campussync.service.ExamPaymentService;
import com.campussync.service.ExaminationFormService;
import com.campussync.service.ExaminationScheduleService;
import com.campussync.service.ExaminationSessionService;
import com.campussync.service.FeeConcessionService;
import com.campussync.service.HallTicketPdfService;
import com.campussync.service.HallTicketService;
import com.campussync.service.StudentService;
import com.campussync.service.TuitionPaymentReceiptPdfService;
import com.campussync.service.TuitionPaymentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/student")
public class StudentController {

    private final StudentService studentService;
    private final FeeConcessionService feeConcessionService;
    private final ExaminationFormService examinationFormService;
    private final ExaminationSessionService examinationSessionService;
    private final ExaminationScheduleService examinationScheduleService;
    private final HallTicketService hallTicketService;
    private final HallTicketPdfService hallTicketPdfService;
    private final ExamFeeCalculationService examFeeCalculationService;
    private final ExamPaymentService examPaymentService;
    private final TuitionPaymentService tuitionPaymentService;
    private final TuitionPaymentReceiptPdfService tuitionPaymentReceiptPdfService;

    public StudentController(
            StudentService studentService,
            FeeConcessionService feeConcessionService,
            ExaminationFormService examinationFormService,
            ExaminationSessionService examinationSessionService,
            ExaminationScheduleService examinationScheduleService,
            HallTicketService hallTicketService,
            HallTicketPdfService hallTicketPdfService,
            ExamFeeCalculationService examFeeCalculationService,
            ExamPaymentService examPaymentService,
            TuitionPaymentService tuitionPaymentService,
            TuitionPaymentReceiptPdfService tuitionPaymentReceiptPdfService) {
        this.studentService = studentService;
        this.feeConcessionService = feeConcessionService;
        this.examinationFormService = examinationFormService;
        this.examinationSessionService = examinationSessionService;
        this.examinationScheduleService = examinationScheduleService;
        this.hallTicketService = hallTicketService;
        this.hallTicketPdfService = hallTicketPdfService;
        this.examFeeCalculationService = examFeeCalculationService;
        this.examPaymentService = examPaymentService;
        this.tuitionPaymentService = tuitionPaymentService;
        this.tuitionPaymentReceiptPdfService = tuitionPaymentReceiptPdfService;
    }

    @GetMapping("/profile")
    @PreAuthorize("hasAuthority('STUDENT_PROFILE_VIEW_OWN')")
    public ResponseEntity<StudentProfileResponseDTO> getMyProfile(
            Authentication authentication) {

        StudentProfileResponseDTO profile =
                studentService.getMyProfile(authentication.getName());

        return ResponseEntity.ok(profile);
    }

    @GetMapping("/assignments")
    @PreAuthorize("hasAuthority('ASSIGNMENT_VIEW_OWN')")
    public ResponseEntity<List<AssignmentProgressDTO>> getMyAssignments(
            Authentication authentication) {

        String email = authentication.getName();

        List<AssignmentProgressDTO> assignments =
                studentService.getMyAssignments(email);

        return ResponseEntity.ok(assignments);
    }

    @PostMapping("/assignments/{assignmentId}/submit")
    @PreAuthorize("hasAuthority('ASSIGNMENT_SUBMIT_OWN')")
    public ResponseEntity<StudentAssignmentSubmissionResponseDTO> submitAssignment(
            @PathVariable Long assignmentId,
            @Valid @RequestBody StudentAssignmentSubmissionRequestDTO request,
            Authentication authentication) {

        StudentAssignmentSubmissionResponseDTO response =
                studentService.submitAssignment(
                        assignmentId,
                        request,
                        authentication.getName()
                );

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/results")
    @PreAuthorize("hasAuthority('EXAM_RESULT_VIEW_OWN')")
    public ResponseEntity<List<ExamResultResponseDTO>> getMyExamResults(
            Authentication authentication) {

        String email = authentication.getName();

        List<ExamResultResponseDTO> results =
                studentService.getMyExamResults(email);

        return ResponseEntity.ok(results);
    }

    @GetMapping("/fees")
    @PreAuthorize("hasAuthority('FEE_VIEW_OWN')")
    public ResponseEntity<List<StudentFeeDetailsResponseDTO>> getMyFees(
            Authentication authentication) {

        String email = authentication.getName();

        List<StudentFeeDetailsResponseDTO> fees =
                studentService.getMyFeeDetails(email);

        return ResponseEntity.ok(fees);
    }

    @GetMapping("/fees/concessions")
    @PreAuthorize("hasAuthority('FEE_VIEW_OWN')")
    public ResponseEntity<List<FeeConcessionResponseDTO>> getMyConcessionRequests(
            Authentication authentication) {

        return ResponseEntity.ok(
                feeConcessionService.getMyRequests(authentication.getName())
        );
    }

    @PostMapping("/fees/concessions")
    @PreAuthorize("hasAuthority('FEE_CONCESSION_REQUEST')")
    public ResponseEntity<FeeConcessionResponseDTO> requestFeeConcession(
            @Valid @RequestBody FeeConcessionRequestDTO request,
            Authentication authentication) {

        String email = authentication.getName();

        FeeConcessionResponseDTO response =
                feeConcessionService.requestConcession(request, email);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/installments/payments/{orderId}/capture")
    @PreAuthorize("hasAuthority('FEE_VIEW_OWN')")
    public ResponseEntity<TuitionPaymentResponseDTO> captureTuitionPayment(
            @PathVariable String orderId,
            Authentication authentication) {

        TuitionPaymentResponseDTO response =
                tuitionPaymentService.captureInstallmentPayment(
                        orderId,
                        authentication.getName()
                );

        return ResponseEntity.ok(response);
    }

    @GetMapping("/exam-fee-eligibility")
    @PreAuthorize("hasAuthority('EXAM_ELIGIBILITY_VIEW_OWN')")
    public ResponseEntity<ExamFeeEligibilityResponseDTO> getMyExamFeeEligibility(
            Authentication authentication) {

        String email = authentication.getName();

        ExamFeeEligibilityResponseDTO eligibility =
                studentService.checkMyExamFeeEligibility(email);

        return ResponseEntity.ok(eligibility);
    }

    @GetMapping("/examination-sessions/available")
    @PreAuthorize("hasAuthority('EXAM_SESSION_VIEW')")
    public ResponseEntity<List<ExaminationSessionResponseDTO>> getAvailableExaminationSessions() {
        return ResponseEntity.ok(examinationSessionService.getAvailableSessions());
    }

    @GetMapping("/examination-schedules")
    @PreAuthorize("hasAuthority('EXAM_SESSION_VIEW')")
    public ResponseEntity<List<ExamScheduleResponseDTO>>
            getMyExaminationSchedule(Authentication authentication) {

        return ResponseEntity.ok(
                examinationScheduleService.getMyExamSchedule(
                        authentication.getName()
                )
        );
    }

    @GetMapping("/examination-forms/preview/{sessionId}")
    @PreAuthorize("hasAuthority('EXAM_FORM_SUBMIT')")
    public ResponseEntity<List<ExaminationSubjectPreviewDTO>> previewExaminationSubjects(
            @PathVariable Long sessionId,
            Authentication authentication) {

        List<ExaminationSubjectPreviewDTO> subjects =
                examinationFormService.previewSubjects(
                        authentication.getName(),
                        sessionId
                );

        return ResponseEntity.ok(subjects);
    }

    @PostMapping("/examination-forms")
    @PreAuthorize("hasAuthority('EXAM_FORM_SUBMIT')")
    public ResponseEntity<ExaminationFormResponseDTO> submitForm(
            @Valid @RequestBody ExaminationFormRequestDTO request,
            Authentication authentication) {

        ExaminationFormResponseDTO response =
                examinationFormService.submitForm(
                        authentication.getName(),
                        request
                );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(response);
    }

    @GetMapping("/examination-forms")
    @PreAuthorize("hasAuthority('EXAM_FORM_VIEW_OWN')")
    public ResponseEntity<List<ExaminationFormResponseDTO>> getMyForms(
            Authentication authentication) {

        return ResponseEntity.ok(
                examinationFormService.getMyForms(
                        authentication.getName()
                )
        );
    }

    @GetMapping("/examination-forms/{formId}/subjects")
    @PreAuthorize("hasAuthority('EXAM_FORM_VIEW_OWN')")
    public ResponseEntity<List<ExaminationFormSubjectResponseDTO>>
            getMyExaminationFormSubjects(
                    @PathVariable Long formId,
                    Authentication authentication) {

        return ResponseEntity.ok(
                examinationFormService.getMySavedSubjects(
                        formId,
                        authentication.getName()
                )
        );
    }

    @GetMapping("/exam-fees/{formId}")
    @PreAuthorize("hasAuthority('EXAM_FORM_VIEW_OWN')")
    public ResponseEntity<ExamFeeBreakdownResponseDTO> getMyExamFeeBreakdown(
            @PathVariable Long formId,
            Authentication authentication) {

        return ResponseEntity.ok(
                examFeeCalculationService.getStudentFeeBreakdown(
                        formId,
                        authentication.getName()
                )
        );
    }

    @PostMapping("/exam-fees/{formId}/payments")
    @PreAuthorize("hasAuthority('PAYMENT_INITIATE')")
    public ResponseEntity<ExamPaymentResponseDTO> initiateExamPayment(
            @PathVariable Long formId,
            @Valid @RequestBody(required = false) ExamPaymentInitiationRequestDTO request,
            Authentication authentication) {

        ExamPaymentResponseDTO response =
                examPaymentService.initiatePayment(
                        formId,
                        request,
                        authentication.getName()
                );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(response);
    }

    @PostMapping("/exam-payments/{orderId}/capture")
    @PreAuthorize("hasAuthority('PAYMENT_INITIATE')")
    public ResponseEntity<ExamPaymentResponseDTO> captureExamPayment(
            @PathVariable String orderId,
            Authentication authentication) {

        ExamPaymentResponseDTO response =
                examPaymentService.capturePayment(
                        orderId,
                        authentication.getName()
                );

        return ResponseEntity.ok(response);
    }

    @GetMapping("/exam-fees/{formId}/payments")
    @PreAuthorize("hasAuthority('EXAM_FORM_VIEW_OWN')")
    public ResponseEntity<List<ExamPaymentHistoryResponseDTO>> getMyExamPaymentHistory(
            @PathVariable Long formId,
            Authentication authentication) {

        return ResponseEntity.ok(
                examPaymentService.getStudentPaymentHistory(
                        formId,
                        authentication.getName()
                )
        );
    }

    @GetMapping("/lecture-notes")
    @PreAuthorize("hasAuthority('LECTURE_NOTE_VIEW')")
    public ResponseEntity<List<LectureNoteResponseDTO>> getMyLectureNotes(
            Authentication authentication) {

        String email = authentication.getName();

        List<LectureNoteResponseDTO> notes =
                studentService.getMyLectureNotes(email);

        return ResponseEntity.ok(notes);
    }

    @GetMapping("/timetable")
    @PreAuthorize("hasAuthority('TIMETABLE_VIEW_OWN')")
    public ResponseEntity<List<TimetableResponseDTO>> getMyTimetable(
            Authentication authentication) {

        String email = authentication.getName();

        List<TimetableResponseDTO> timetable =
                studentService.getMyTimetable(email);

        return ResponseEntity.ok(timetable);
    }

    @GetMapping("/leave-requests")
    @PreAuthorize("hasAuthority('LEAVE_REQUEST_VIEW_OWN')")
    public ResponseEntity<List<LeaveRequestResponseDTO>> getMyLeaveRequests(
            Authentication authentication) {

        String email = authentication.getName();

        List<LeaveRequestResponseDTO> leaveRequests =
                studentService.getMyLeaveRequests(email);

        return ResponseEntity.ok(leaveRequests);
    }

    @PostMapping("/leave-requests")
    @PreAuthorize("hasAuthority('LEAVE_REQUEST_SUBMIT_OWN')")
    public ResponseEntity<LeaveRequestResponseDTO> submitLeaveRequest(
            @Valid @RequestBody StudentLeaveRequestDTO request,
            Authentication authentication) {

        LeaveRequestResponseDTO response =
                studentService.submitLeaveRequest(
                        request,
                        authentication.getName()
                );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(response);
    }

    @GetMapping("/announcements")
    @PreAuthorize("hasAuthority('NOTICE_VIEW')")
    public ResponseEntity<List<AnnouncementResponseDTO>> getMyAnnouncements() {

        List<AnnouncementResponseDTO> announcements =
                studentService.getMyAnnouncements();

        return ResponseEntity.ok(announcements);
    }

    @GetMapping("/hall-tickets")
    @PreAuthorize("hasAuthority('HALL_TICKET_VIEW_OWN')")
    public ResponseEntity<List<HallTicketResponseDTO>> getMyHallTickets(
            Authentication authentication) {

        return ResponseEntity.ok(
                hallTicketService.getMyPublishedHallTickets(
                        authentication.getName()));
    }

    @GetMapping("/hall-tickets/{hallTicketId}")
    @PreAuthorize("hasAuthority('HALL_TICKET_VIEW_OWN')")
    public ResponseEntity<HallTicketResponseDTO> getMyHallTicket(
            @PathVariable Long hallTicketId,
            Authentication authentication) {

        return ResponseEntity.ok(
                hallTicketService.getMyPublishedHallTicket(
                        hallTicketId,
                        authentication.getName()));
    }

    @GetMapping("/hall-tickets/{hallTicketId}/download")
    @PreAuthorize("hasAuthority('HALL_TICKET_VIEW_OWN')")
    public ResponseEntity<byte[]> downloadHallTicket(
            @PathVariable Long hallTicketId,
            Authentication authentication) {

        byte[] pdf = hallTicketPdfService.generateHallTicketPdf(
                hallTicketId,
                authentication.getName());

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=HallTicket-" + hallTicketId + ".pdf"
                )
                .body(pdf);
    }

    @GetMapping("/tuition-payments")
    @PreAuthorize("hasAuthority('FEE_VIEW_OWN')")
    public ResponseEntity<List<TuitionPaymentDetailsResponseDTO>> getMyTuitionPaymentHistory(
            Authentication authentication) {

        return ResponseEntity.ok(
                studentService.getMyTuitionPaymentHistory(authentication.getName())
        );
    }

    @GetMapping("/tuition-payments/{paymentId}")
    @PreAuthorize("hasAuthority('FEE_VIEW_OWN')")
    public ResponseEntity<TuitionPaymentDetailsResponseDTO> getMyTuitionPaymentDetails(
            @PathVariable Long paymentId,
            Authentication authentication) {

        return ResponseEntity.ok(
                studentService.getMyTuitionPaymentDetails(
                        paymentId, authentication.getName()
                )
        );
    }

    @GetMapping("/tuition-payments/{paymentId}/receipt")
    @PreAuthorize("hasAuthority('FEE_VIEW_OWN')")
    public ResponseEntity<TuitionPaymentReceiptResponseDTO> getMyTuitionPaymentReceipt(
            @PathVariable Long paymentId,
            Authentication authentication) {

        return ResponseEntity.ok(
                studentService.getMyTuitionPaymentReceipt(
                        paymentId, authentication.getName()
                )
        );
    }

    @GetMapping("/tuition-payments/{paymentId}/receipt/download")
    @PreAuthorize("hasAuthority('FEE_VIEW_OWN')")
    public ResponseEntity<byte[]> downloadMyTuitionPaymentReceipt(
            @PathVariable Long paymentId,
            Authentication authentication) {

        TuitionPaymentReceiptResponseDTO receipt =
                studentService.getMyTuitionPaymentReceipt(
                        paymentId,
                        authentication.getName()
                );

        byte[] pdf =
                tuitionPaymentReceiptPdfService.generateReceiptPdf(receipt);

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=Tuition-Receipt-"
                                + receipt.getReceiptNumber() + ".pdf"
                )
                .body(pdf);
    }
}
