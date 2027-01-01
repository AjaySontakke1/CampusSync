package com.campussync.controller;

import com.campussync.dto.AnnouncementResponseDTO;
import com.campussync.dto.AssignmentProgressDTO;
import com.campussync.dto.AttendanceResponseDTO;
import com.campussync.dto.ExamResultResponseDTO;
import com.campussync.dto.FeeResponseDTO;
import com.campussync.dto.response.FeeConcessionResponseDTO;
import com.campussync.dto.response.ParentChildFeeDetailsResponseDTO;
import com.campussync.dto.response.TuitionPaymentDetailsResponseDTO;
import com.campussync.dto.response.TuitionPaymentReceiptResponseDTO;
import com.campussync.dto.response.TuitionPaymentResponseDTO;
import com.campussync.dto.LeaveRequestResponseDTO;
import com.campussync.dto.LectureNoteResponseDTO;
import com.campussync.dto.StudentResponseDTO;
import com.campussync.dto.TimetableResponseDTO;
import com.campussync.service.ParentService;
import com.campussync.service.TuitionPaymentReceiptPdfService;
import com.campussync.service.TuitionPaymentService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/parent")
public class ParentController {

    private final ParentService parentService;
    private final TuitionPaymentService tuitionPaymentService;
    private final TuitionPaymentReceiptPdfService tuitionPaymentReceiptPdfService;

    public ParentController(
            ParentService parentService,
            TuitionPaymentService tuitionPaymentService,
            TuitionPaymentReceiptPdfService tuitionPaymentReceiptPdfService) {
        this.parentService = parentService;
        this.tuitionPaymentService = tuitionPaymentService;
        this.tuitionPaymentReceiptPdfService = tuitionPaymentReceiptPdfService;
    }

    @GetMapping("/students")
    @PreAuthorize("hasAuthority('CHILD_PROFILE_VIEW')")
    public ResponseEntity<List<StudentResponseDTO>> getMyStudents(Authentication authentication) {
        String email = authentication.getName();
        List<StudentResponseDTO> students = parentService.getMyStudents(email);
        return ResponseEntity.ok(students);
    }

    @GetMapping("/students/{studentId}")
    @PreAuthorize("hasAuthority('CHILD_PROFILE_VIEW')")
    public ResponseEntity<StudentResponseDTO> getMyStudent(
            @PathVariable Long studentId,
            Authentication authentication) {
        String email = authentication.getName();
        StudentResponseDTO student = parentService.getMyStudent(email, studentId);
        return ResponseEntity.ok(student);
    }

    @GetMapping("/students/{studentId}/attendance")
    @PreAuthorize("hasAuthority('CHILD_ATTENDANCE_VIEW')")
    public ResponseEntity<AttendanceResponseDTO> getChildAttendance(
            @PathVariable Long studentId,
            Authentication authentication) {
        String email = authentication.getName();
        AttendanceResponseDTO attendance = parentService.getChildAttendance(email, studentId);
        return ResponseEntity.ok(attendance);
    }

    @GetMapping("/students/{studentId}/results")
    @PreAuthorize("hasAuthority('CHILD_EXAM_RESULT_VIEW')")
    public ResponseEntity<List<ExamResultResponseDTO>> getChildExamResults(
            @PathVariable Long studentId,
            Authentication authentication) {
        String email = authentication.getName();
        List<ExamResultResponseDTO> results = parentService.getChildExamResults(email, studentId);
        return ResponseEntity.ok(results);
    }

    @GetMapping("/students/{studentId}/fees")
    @PreAuthorize("hasAuthority('CHILD_FEE_VIEW')")
    public ResponseEntity<List<FeeResponseDTO>> getChildFees(
            @PathVariable Long studentId,
            Authentication authentication) {
        String email = authentication.getName();
        List<FeeResponseDTO> fees = parentService.getChildFees(email, studentId);
        return ResponseEntity.ok(fees);
    }

    @GetMapping("/children/fees")
    @PreAuthorize("hasAuthority('CHILD_FEE_VIEW')")
    public ResponseEntity<List<ParentChildFeeDetailsResponseDTO>>
            getMyChildrenFeeDetails(Authentication authentication) {

        List<ParentChildFeeDetailsResponseDTO> response =
                parentService.getMyChildrenFeeDetails(
                        authentication.getName()
                );

        return ResponseEntity.ok(response);
    }

    @GetMapping("/students/{studentId}/fees/concessions")
    @PreAuthorize("hasAuthority('CHILD_FEE_VIEW')")
    public ResponseEntity<List<FeeConcessionResponseDTO>> getChildConcessionRequests(
            @PathVariable Long studentId,
            Authentication authentication) {

        return ResponseEntity.ok(
                parentService.getChildConcessionRequests(
                        authentication.getName(),
                        studentId
                )
        );
    }

    @PostMapping("/installments/payments/{orderId}/capture")
    @PreAuthorize("hasAuthority('CHILD_FEE_VIEW')")
    public ResponseEntity<TuitionPaymentResponseDTO> captureChildTuitionPayment(
            @PathVariable String orderId,
            Authentication authentication) {

        TuitionPaymentResponseDTO response =
                tuitionPaymentService.captureInstallmentPayment(
                        orderId,
                        authentication.getName()
                );

        return ResponseEntity.ok(response);
    }

    @GetMapping("/students/{studentId}/assignments")
    @PreAuthorize("hasAuthority('CHILD_ASSIGNMENT_VIEW')")
    public ResponseEntity<List<AssignmentProgressDTO>> getChildAssignmentProgress(
            @PathVariable Long studentId,
            Authentication authentication) {
        String email = authentication.getName();
        List<AssignmentProgressDTO> assignments = parentService.getChildAssignmentProgress(email, studentId);
        return ResponseEntity.ok(assignments);
    }

    @GetMapping("/students/{studentId}/lecture-notes")
    @PreAuthorize("hasAuthority('CHILD_LECTURE_NOTE_VIEW')")
    public ResponseEntity<List<LectureNoteResponseDTO>> getChildLectureNotes(
            @PathVariable Long studentId,
            Authentication authentication) {
        String email = authentication.getName();
        List<LectureNoteResponseDTO> notes = parentService.getChildLectureNotes(email, studentId);
        return ResponseEntity.ok(notes);
    }

    @GetMapping("/students/{studentId}/timetable")
    @PreAuthorize("hasAuthority('CHILD_TIMETABLE_VIEW')")
    public ResponseEntity<List<TimetableResponseDTO>> getChildTimetable(
            @PathVariable Long studentId,
            Authentication authentication) {
        String email = authentication.getName();
        List<TimetableResponseDTO> timetable = parentService.getChildTimetable(email, studentId);
        return ResponseEntity.ok(timetable);
    }

    @GetMapping("/announcements")
    @PreAuthorize("hasAuthority('CHILD_NOTICE_VIEW')")
    public ResponseEntity<List<AnnouncementResponseDTO>> getAnnouncements(
            Authentication authentication) {
        String email = authentication.getName();
        List<AnnouncementResponseDTO> announcements = parentService.getActiveAnnouncements(email);
        return ResponseEntity.ok(announcements);
    }

    @GetMapping("/students/{studentId}/leave-requests")
    @PreAuthorize("hasAuthority('CHILD_LEAVE_REQUEST_VIEW')")
    public ResponseEntity<List<LeaveRequestResponseDTO>> getChildLeaveRequests(
            @PathVariable Long studentId,
            Authentication authentication) {
        String email = authentication.getName();
        List<LeaveRequestResponseDTO> leaveRequests = parentService.getChildLeaveRequests(email, studentId);
        return ResponseEntity.ok(leaveRequests);
    }

    @GetMapping("/students/{studentId}/tuition-payments")
    @PreAuthorize("hasAuthority('CHILD_FEE_VIEW')")
    public ResponseEntity<List<TuitionPaymentDetailsResponseDTO>> getChildTuitionPaymentHistory(
            @PathVariable Long studentId,
            Authentication authentication) {

        return ResponseEntity.ok(
                parentService.getChildTuitionPaymentHistory(
                        authentication.getName(), studentId
                )
        );
    }

    @GetMapping("/students/{studentId}/tuition-payments/{paymentId}")
    @PreAuthorize("hasAuthority('CHILD_FEE_VIEW')")
    public ResponseEntity<TuitionPaymentDetailsResponseDTO> getChildTuitionPaymentDetails(
            @PathVariable Long studentId,
            @PathVariable Long paymentId,
            Authentication authentication) {

        return ResponseEntity.ok(
                parentService.getChildTuitionPaymentDetails(
                        authentication.getName(), studentId, paymentId
                )
        );
    }

    @GetMapping("/students/{studentId}/tuition-payments/{paymentId}/receipt")
    @PreAuthorize("hasAuthority('CHILD_FEE_VIEW')")
    public ResponseEntity<TuitionPaymentReceiptResponseDTO> getChildTuitionPaymentReceipt(
            @PathVariable Long studentId,
            @PathVariable Long paymentId,
            Authentication authentication) {

        return ResponseEntity.ok(
                parentService.getChildTuitionPaymentReceipt(
                        authentication.getName(), studentId, paymentId
                )
        );
    }

    @GetMapping(
            "/students/{studentId}/tuition-payments/{paymentId}/receipt/download"
    )
    @PreAuthorize("hasAuthority('CHILD_FEE_VIEW')")
    public ResponseEntity<byte[]> downloadChildTuitionPaymentReceipt(
            @PathVariable Long studentId,
            @PathVariable Long paymentId,
            Authentication authentication) {

        TuitionPaymentReceiptResponseDTO receipt =
                parentService.getChildTuitionPaymentReceipt(
                        authentication.getName(),
                        studentId,
                        paymentId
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
