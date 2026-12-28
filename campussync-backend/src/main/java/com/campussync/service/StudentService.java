package com.campussync.service;

import com.campussync.dto.AnnouncementResponseDTO;
import com.campussync.dto.AssignmentProgressDTO;
import com.campussync.dto.AttendanceRecordDTO;
import com.campussync.dto.AttendanceResponseDTO;
import com.campussync.dto.ExamResultResponseDTO;
import com.campussync.dto.FeeResponseDTO;
import com.campussync.dto.LectureNoteResponseDTO;
import com.campussync.dto.LeaveRequestResponseDTO;
import com.campussync.dto.TimetableResponseDTO;
import com.campussync.dto.request.StudentAssignmentSubmissionRequestDTO;
import com.campussync.dto.request.StudentLeaveRequestDTO;
import com.campussync.dto.response.ExamFeeEligibilityResponseDTO;
import com.campussync.dto.response.PaymentHistoryResponseDTO;
import com.campussync.dto.response.StudentAssignmentSubmissionResponseDTO;
import com.campussync.dto.response.StudentFeeDetailsResponseDTO;
import com.campussync.dto.response.StudentProfileResponseDTO;
import com.campussync.dto.response.TuitionPaymentDetailsResponseDTO;
import com.campussync.dto.response.TuitionPaymentReceiptResponseDTO;
import com.campussync.entity.Announcement;
import com.campussync.entity.Assignment;
import com.campussync.entity.AssignmentSubmission;
import com.campussync.entity.Attendance;
import com.campussync.entity.CourseEnrollment;
import com.campussync.entity.ExamResult;
import com.campussync.entity.Fee;
import com.campussync.entity.LectureNote;
import com.campussync.entity.LeaveRequest;
import com.campussync.entity.Parent;
import com.campussync.entity.Payment;
import com.campussync.entity.Student;
import com.campussync.entity.Timetable;
import com.campussync.entity.User;
import com.campussync.enums.AttendanceStatus;
import com.campussync.enums.LeaveStatus;
import com.campussync.enums.PaymentStatus;
import com.campussync.enums.SubmissionStatus;
import com.campussync.exception.ResourceNotFoundException;
import com.campussync.repository.AnnouncementRepository;
import com.campussync.repository.AssignmentRepository;
import com.campussync.repository.AssignmentSubmissionRepository;
import com.campussync.repository.AttendanceRepository;
import com.campussync.repository.CourseEnrollmentRepository;
import com.campussync.repository.ExamResultRepository;
import com.campussync.repository.FeeRepository;
import com.campussync.repository.LectureNoteRepository;
import com.campussync.repository.LeaveRequestRepository;
import com.campussync.repository.PaymentRepository;
import com.campussync.repository.StudentRepository;
import com.campussync.repository.TimetableRepository;
import com.campussync.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class StudentService {

    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final CourseEnrollmentRepository courseEnrollmentRepository;
    private final AssignmentRepository assignmentRepository;
    private final AssignmentSubmissionRepository assignmentSubmissionRepository;
    private final AttendanceRepository attendanceRepository;
    private final ExamResultRepository examResultRepository;
    private final FeeRepository feeRepository;
    private final LectureNoteRepository lectureNoteRepository;
    private final TimetableRepository timetableRepository;
    private final LeaveRequestRepository leaveRequestRepository;
    private final AnnouncementRepository announcementRepository;
    private final PaymentRepository paymentRepository;
    private final ExamEligibilityService examEligibilityService;

    @Transactional(readOnly = true)
    public List<AssignmentProgressDTO> getMyAssignments(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Student student = studentRepository.findByUser(user)
                .orElseThrow(() -> new RuntimeException("Student profile not found"));

        CourseEnrollment enrollment = courseEnrollmentRepository
                .findByStudentAndActiveTrue(student)
                .orElseThrow(() -> new RuntimeException("Active enrollment not found"));

        List<Assignment> assignments = assignmentRepository.findByCourseAndSemesterAndAcademicYear(
                enrollment.getCourse(),
                enrollment.getSemester(),
                enrollment.getAcademicYear()
        );

        List<AssignmentSubmission> submissions = assignmentSubmissionRepository.findByStudent(student);

        return assignments.stream()
                .map(assignment -> {
                    AssignmentSubmission submission = submissions.stream()
                            .filter(s -> s.getAssignment().getAssignmentId().equals(assignment.getAssignmentId()))
                            .findFirst()
                            .orElse(null);

                    return AssignmentProgressDTO.builder()
                            .assignmentId(assignment.getAssignmentId())
                            .title(assignment.getTitle())
                            .description(assignment.getDescription())
                            .subjectName(assignment.getSubject() != null ? assignment.getSubject().getSubjectName() : null)
                            .teacherName(assignment.getTeacher() != null && assignment.getTeacher().getUser() != null
                                    ? assignment.getTeacher().getUser().getFirstName()
                                    : null)
                            .assignedDate(assignment.getAssignedDate())
                            .dueDate(assignment.getDueDate())
                            .attachmentUrl(assignment.getAttachmentUrl())
                            .active(assignment.isActive())
                            .submissionId(submission != null ? submission.getSubmissionId() : null)
                            .submissionDate(submission != null ? submission.getSubmissionDate() : null)
                            .fileUrl(submission != null ? submission.getFileUrl() : null)
                            .submissionStatus(submission != null ? submission.getStatus().name() : null)
                            .marks(submission != null ? submission.getMarks() : null)
                            .feedback(submission != null ? submission.getFeedback() : null)
                            .build();
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public AttendanceResponseDTO getMyAttendance(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Student student = studentRepository.findByUser(user)
                .orElseThrow(() -> new RuntimeException("Student profile not found"));

        List<Attendance> attendanceList = attendanceRepository.findByStudent(student);

        int totalClasses = attendanceList.size();
        int presentCount = (int) attendanceList.stream()
                .filter(a -> a.getStatus() == AttendanceStatus.PRESENT)
                .count();
        int absentCount = totalClasses - presentCount;
        double percentage = totalClasses > 0 ? ((double) presentCount / totalClasses) * 100.0 : 0.0;

        List<AttendanceRecordDTO> records = attendanceList.stream()
                .map(a -> AttendanceRecordDTO.builder()
                        .attendanceId(a.getAttendanceId())
                        .subjectName(a.getSubject() != null ? a.getSubject().getSubjectName() : null)
                        .attendanceDate(a.getAttendanceDate())
                        .status(a.getStatus().name())
                        .remarks(a.getRemarks())
                        .build())
                .toList();

        return AttendanceResponseDTO.builder()
                .totalClasses(totalClasses)
                .presentCount(presentCount)
                .absentCount(absentCount)
                .attendancePercentage(Math.round(percentage * 100.0) / 100.0)
                .records(records)
                .build();
    }

    @Transactional(readOnly = true)
    public List<ExamResultResponseDTO> getMyExamResults(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Student student = studentRepository.findByUser(user)
                .orElseThrow(() -> new RuntimeException("Student profile not found"));

        List<ExamResult> results = examResultRepository.findByStudentAndPublishedTrue(student);

        return results.stream()
                .map(result -> ExamResultResponseDTO.builder()
                        .resultId(result.getResultId())
                        .examTitle(result.getExam() != null ? result.getExam().getTitle() : null)
                        .examType(result.getExam() != null && result.getExam().getExamType() != null ? result.getExam().getExamType().name() : null)
                        .subjectName(result.getExam() != null && result.getExam().getSubject() != null
                                ? result.getExam().getSubject().getSubjectName()
                                : null)
                        .examDate(result.getExam() != null ? result.getExam().getExamDate() : null)
                        .marksObtained(result.getMarksObtained())
                        .maxMarks(result.getMaxMarks())
                        .grade(result.getGrade())
                        .status(result.getStatus() != null ? result.getStatus().name() : null)
                        .remarks(result.getRemarks())
                        .publishedAt(result.getPublishedAt())
                        .build())
                .toList();
    }

    @Transactional(readOnly = true)
    public List<FeeResponseDTO> getMyFees(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Student student = studentRepository.findByUser(user)
                .orElseThrow(() -> new RuntimeException("Student profile not found"));

        List<Fee> fees = feeRepository.findByStudent(student);

        return fees.stream()
                .map(fee -> FeeResponseDTO.builder()
                        .feeId(fee.getFeeId())
                        .courseName(fee.getCourse() != null
                                ? fee.getCourse().getCourseName()
                                : null)
                        .semesterName(fee.getSemester() != null
                                ? fee.getSemester().getSemesterName()
                                : null)
                        .academicYear(fee.getAcademicYear() != null
                                ? fee.getAcademicYear().getName()
                                : null)
                        .totalAmount(fee.getTotalAmount())
                        .paidAmount(fee.getPaidAmount())
                        .remainingAmount(fee.getRemainingAmount())
                        .dueDate(fee.getDueDate())
                        .status(fee.getStatus() != null
                                ? fee.getStatus().name()
                                : null)
                        .build())
                .toList();
    }

    @Transactional(readOnly = true)
    public List<LectureNoteResponseDTO> getMyLectureNotes(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Student student = studentRepository.findByUser(user)
                .orElseThrow(() -> new RuntimeException("Student profile not found"));

        CourseEnrollment enrollment = courseEnrollmentRepository
                .findByStudentAndActiveTrue(student)
                .orElseThrow(() -> new RuntimeException("Active enrollment not found"));

        List<LectureNote> notes =
                lectureNoteRepository.findBySubjectSemesterAndAcademicYear(
                        enrollment.getSemester(),
                        enrollment.getAcademicYear()
                );

        return notes.stream()
                .map(note -> LectureNoteResponseDTO.builder()
                        .noteId(note.getNoteId())
                        .title(note.getTitle())
                        .description(note.getDescription())
                        .subjectName(note.getSubject() != null
                                ? note.getSubject().getSubjectName()
                                : null)
                        .teacherName(note.getTeacher() != null
                                && note.getTeacher().getUser() != null
                                ? note.getTeacher().getUser().getFirstName()
                                : null)
                        .fileName(note.getFileName())
                        .fileType(note.getFileType())
                        .fileSize(note.getFileSize())
                        .fileUrl(note.getFileUrl())
                        .uploadedAt(note.getUploadedAt())
                        .active(note.isActive())
                        .build())
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TimetableResponseDTO> getMyTimetable(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Student student = studentRepository.findByUser(user)
                .orElseThrow(() -> new RuntimeException("Student profile not found"));

        CourseEnrollment enrollment = courseEnrollmentRepository
                .findByStudentAndActiveTrue(student)
                .orElseThrow(() -> new RuntimeException("Active enrollment not found"));

        List<Timetable> timetableList =
                timetableRepository.findByCourseAndSemesterOrderByDayOfWeekAscStartTimeAsc(
                        enrollment.getCourse(),
                        enrollment.getSemester()
                );

        return timetableList.stream()
                .map(timetable -> TimetableResponseDTO.builder()
                        .timetableId(timetable.getTimetableId())
                        .subjectName(timetable.getSubject() != null
                                ? timetable.getSubject().getSubjectName()
                                : null)
                        .teacherName(timetable.getTeacher() != null
                                && timetable.getTeacher().getUser() != null
                                ? timetable.getTeacher().getUser().getFirstName()
                                : null)
                        .dayOfWeek(timetable.getDayOfWeek())
                        .startTime(timetable.getStartTime())
                        .endTime(timetable.getEndTime())
                        .roomNumber(timetable.getRoomNumber())
                        .division(timetable.getDivision())
                        .build())
                .toList();
    }

    @Transactional(readOnly = true)
    public List<LeaveRequestResponseDTO> getMyLeaveRequests(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Student student = studentRepository.findByUser(user)
                .orElseThrow(() -> new RuntimeException("Student profile not found"));

        List<LeaveRequest> leaveRequests =
                leaveRequestRepository.findByStudentOrderByAppliedAtDesc(student);

        return leaveRequests.stream()
                .map(leaveRequest -> LeaveRequestResponseDTO.builder()
                        .leaveRequestId(leaveRequest.getLeaveRequestId())
                        .fromDate(leaveRequest.getFromDate())
                        .toDate(leaveRequest.getToDate())
                        .reason(leaveRequest.getReason())
                        .status(leaveRequest.getStatus() != null
                                ? leaveRequest.getStatus().name()
                                : null)
                        .appliedAt(leaveRequest.getAppliedAt())
                        .approvedByName(leaveRequest.getApprovedBy() != null
                                && leaveRequest.getApprovedBy().getUser() != null
                                ? leaveRequest.getApprovedBy().getUser().getFirstName()
                                : null)
                        .approvedAt(leaveRequest.getApprovedAt())
                        .remarks(leaveRequest.getRemarks())
                        .build())
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AnnouncementResponseDTO> getMyAnnouncements() {

        List<Announcement> announcements =
                announcementRepository.findByActiveTrueOrderByCreatedAtDesc();

        return announcements.stream()
                .map(announcement -> AnnouncementResponseDTO.builder()
                        .announcementId(announcement.getAnnouncementId())
                        .title(announcement.getTitle())
                        .message(announcement.getMessage())
                        .priority(announcement.getPriority() != null
                                ? announcement.getPriority().name()
                                : null)
                        .createdAt(announcement.getCreatedAt())
                        .expiresAt(announcement.getExpiresAt())
                        .build())
                .toList();
    }

    @Transactional(readOnly = true)
    public List<StudentFeeDetailsResponseDTO> getMyFeeDetails(
            String email) {

        // 1. Find logged-in student's profile
        Student student = studentRepository.findByUser_Email(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Student not found"));

        // 2. Get all fee records of this student
        List<Fee> fees = feeRepository.findByStudent(student);

        // 3. Convert each fee into response DTO
        return fees.stream()
                .map(fee -> {

                    // 4. Get payment history for this fee
                    List<PaymentHistoryResponseDTO> history =
                            paymentRepository
                                    .findByFeeOrderByPaymentDateDesc(fee)
                                    .stream()
                                    .map(payment ->
                                            PaymentHistoryResponseDTO.builder()
                                                    .paymentId(payment.getPaymentId())
                                                    .amount(payment.getAmount())
                                                    .transactionId(payment.getTransactionId())
                                                    .paymentMethod(payment.getPaymentMethod())
                                                    .paymentDate(payment.getPaymentDate())
                                                    .status(payment.getStatus())
                                                    .build()
                                    )
                                    .toList();

                    // 5. Return fee details with payment history
                    return StudentFeeDetailsResponseDTO.builder()
                            .feeId(fee.getFeeId())
                            .courseName(fee.getCourse().getCourseName())
                            .semesterName(fee.getSemester().getSemesterName())
                            .academicYear(fee.getAcademicYear().getName())
                            .totalAmount(fee.getTotalAmount())
                            .paidAmount(fee.getPaidAmount())
                            .remainingAmount(fee.getRemainingAmount())
                            .dueDate(fee.getDueDate())
                            .status(fee.getStatus())
                            .paymentHistory(history)
                            .build();
                })
                .toList();
    }

    // Get all tuition payment records of the logged-in student
    @Transactional(readOnly = true)
    public List<TuitionPaymentDetailsResponseDTO> getMyTuitionPaymentHistory(
            String email) {

        Student student = studentRepository.findByUser_Email(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Student not found"));

        List<Payment> payments =
                paymentRepository
                        .findByFee_Student_StudentIdOrderByPaymentDateDesc(
                                student.getStudentId()
                        );

        return payments.stream()
                .map(this::mapToTuitionPaymentDetails)
                .toList();
    }

    // Get one tuition payment belonging to the logged-in student
    @Transactional(readOnly = true)
    public TuitionPaymentDetailsResponseDTO getMyTuitionPaymentDetails(
            Long paymentId,
            String email) {

        Student student = studentRepository.findByUser_Email(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Student not found"));

        Payment payment = paymentRepository
                .findByPaymentIdAndFee_Student_StudentId(
                        paymentId,
                        student.getStudentId()
                )
                .orElseThrow(() ->
                        new ResourceNotFoundException("Payment not found"));

        return mapToTuitionPaymentDetails(payment);
    }

    // Get receipt of a successful tuition payment
    @Transactional(readOnly = true)
    public TuitionPaymentReceiptResponseDTO getMyTuitionPaymentReceipt(
            Long paymentId,
            String email) {

        Student student = studentRepository.findByUser_Email(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Student not found"));

        Payment payment = paymentRepository
                .findByPaymentIdAndFee_Student_StudentId(
                        paymentId,
                        student.getStudentId()
                )
                .orElseThrow(() ->
                        new ResourceNotFoundException("Payment not found"));

        if (payment.getStatus() != PaymentStatus.SUCCESS
                || payment.getReceiptNumber() == null
                || payment.getReceiptNumber().isBlank()) {
            throw new IllegalStateException(
                    "Receipt is available only for successful payments"
            );
        }

        return mapToTuitionPaymentReceipt(payment);
    }

    // Convert Payment entity into payment details DTO
    private TuitionPaymentDetailsResponseDTO mapToTuitionPaymentDetails(
            Payment payment) {

        return TuitionPaymentDetailsResponseDTO.builder()
                .paymentId(payment.getPaymentId())
                .feeId(payment.getFee().getFeeId())
                .installmentId(
                        payment.getInstallment() != null
                                ? payment.getInstallment().getInstallmentId()
                                : null
                )
                .installmentNumber(
                        payment.getInstallment() != null
                                ? payment.getInstallment().getInstallmentNumber()
                                : null
                )
                .amount(payment.getAmount())
                .currency(payment.getOriginalCurrency())
                .transactionId(payment.getTransactionId())
                .paymentMethod(payment.getPaymentMethod())
                .gatewayName(payment.getGatewayName())
                .paymentDate(payment.getPaymentDate())
                .completedAt(payment.getCompletedAt())
                .status(payment.getStatus())
                .build();
    }

    // Convert successful Payment entity into receipt DTO
    private TuitionPaymentReceiptResponseDTO mapToTuitionPaymentReceipt(
            Payment payment) {

        Student student = payment.getFee().getStudent();

        return TuitionPaymentReceiptResponseDTO.builder()
                .paymentId(payment.getPaymentId())
                .receiptNumber(payment.getReceiptNumber())
                .studentName(
                        student.getUser().getFirstName() + " "
                                + student.getUser().getLastName()
                )
                .registrationNumber(student.getRegistrationNumber())
                .courseName(
                        payment.getFee().getCourse() != null
                                ? payment.getFee().getCourse().getCourseName()
                                : null
                )
                .semesterName(
                        payment.getFee().getSemester() != null
                                ? payment.getFee().getSemester().getSemesterName()
                                : null
                )
                .installmentNumber(
                        payment.getInstallment() != null
                                ? payment.getInstallment().getInstallmentNumber()
                                : null
                )
                .amount(payment.getAmount())
                .currency(payment.getOriginalCurrency())
                .paymentDate(payment.getCompletedAt())
                .paymentMethod(payment.getPaymentMethod())
                .transactionId(payment.getTransactionId())
                .gatewayTransactionId(payment.getGatewayTransactionId())
                .status(payment.getStatus())
                .build();
    }

    @Transactional(readOnly = true)
    public ExamFeeEligibilityResponseDTO checkExamFeeEligibility(
            Long studentId) {
        return examEligibilityService.checkEligibility(studentId);
    }

    @Transactional(readOnly = true)
    public ExamFeeEligibilityResponseDTO checkMyExamFeeEligibility(String email) {
        return examEligibilityService.checkEligibility(email);
    }

    @Transactional(readOnly = true)
    public StudentProfileResponseDTO getMyProfile(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        Student student = studentRepository.findByUser(user)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Student profile not found"));

        Parent parent = student.getParent();

        return StudentProfileResponseDTO.builder()
                .studentId(student.getStudentId())
                .rollNumber(student.getRollNumber())
                .registrationNumber(student.getRegistrationNumber())
                .userId(user.getId())
                .username(user.getUsername())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .email(user.getEmail())
                .active(Boolean.TRUE.equals(user.getActive()))
                .emailVerified(user.isEmailVerified())
                .courseId(student.getCourse().getCourseId())
                .courseName(student.getCourse().getCourseName())
                .courseCode(student.getCourse().getCourseCode())
                .semesterId(student.getSemester().getSemesterId())
                .semesterName(student.getSemester().getSemesterName())
                .division(student.getDivision())
                .admissionYear(student.getAdmissionYear())
                .dateOfBirth(student.getDateOfBirth())
                .phone(student.getPhone())
                .address(student.getAddress())
                .parentId(parent != null ? parent.getParentId() : null)
                .parentName(parent != null
                        ? parent.getFirstName() + " " + parent.getLastName()
                        : null)
                .parentEmail(parent != null && parent.getUser() != null
                        ? parent.getUser().getEmail()
                        : null)
                .build();
    }

    @Transactional
    public StudentAssignmentSubmissionResponseDTO submitAssignment(
            Long assignmentId,
            StudentAssignmentSubmissionRequestDTO request,
            String email) {

        // 1. Find the logged-in user
        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        // 2. Find the student's profile
        Student student = studentRepository.findByUser(user)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Student profile not found"));

        // 3. Find the assignment
        Assignment assignment = assignmentRepository.findById(assignmentId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Assignment not found"));

        // 4. Check whether assignment is active
        if (!assignment.isActive()) {
            throw new IllegalStateException("This assignment is inactive");
        }

        // 5. Find active student enrollments
        List<CourseEnrollment> enrollments =
                courseEnrollmentRepository.findAllByStudentAndActiveTrue(student);

        // 6. Check whether student belongs to the assignment's class
        boolean eligible = enrollments.stream().anyMatch(enrollment -> {

            boolean sameCourse = enrollment.getCourse().getCourseId()
                    .equals(assignment.getCourse().getCourseId());

            boolean sameSemester = enrollment.getSemester().getSemesterId()
                    .equals(assignment.getSemester().getSemesterId());

            boolean sameAcademicYear = enrollment.getAcademicYear().getAcademicYearId()
                    .equals(assignment.getAcademicYear().getAcademicYearId());

            boolean sameDivision = assignment.getDivision() == null
                    || assignment.getDivision().isBlank()
                    || Objects.equals(
                            enrollment.getDivision(),
                            assignment.getDivision());

            return sameCourse && sameSemester
                    && sameAcademicYear && sameDivision;
        });

        if (!eligible) {
            throw new IllegalStateException(
                    "You are not eligible to submit this assignment");
        }

        // 7. Check submission deadline
        LocalDate today = LocalDate.now();

        boolean isLate = assignment.getDueDate() != null
                && today.isAfter(assignment.getDueDate());

        // 8. Find existing submission
        AssignmentSubmission submission =
                assignmentSubmissionRepository
                        .findByAssignmentIdAndStudent(assignmentId, student)
                        .orElse(null);

        if (submission != null && isLate) {
            throw new IllegalStateException(
                    "Resubmission is not allowed after the deadline");
        }

        // 9. Create or update submission
        if (submission == null) {
            submission = AssignmentSubmission.builder()
                    .assignment(assignment)
                    .student(student)
                    .build();
        }

        submission.setFileUrl(request.getFileUrl().trim());
        submission.setSubmissionDate(LocalDateTime.now());
        submission.setStatus(
                isLate ? SubmissionStatus.LATE : SubmissionStatus.SUBMITTED
        );

        // 10. Save submission
        AssignmentSubmission savedSubmission =
                assignmentSubmissionRepository.save(submission);

        // 11. Return response
        return StudentAssignmentSubmissionResponseDTO.builder()
                .submissionId(savedSubmission.getSubmissionId())
                .assignmentId(assignment.getAssignmentId())
                .assignmentTitle(assignment.getTitle())
                .fileUrl(savedSubmission.getFileUrl())
                .submissionDate(savedSubmission.getSubmissionDate())
                .status(savedSubmission.getStatus().name())
                .marks(savedSubmission.getMarks())
                .feedback(savedSubmission.getFeedback())
                .build();
    }

    @Transactional
    public LeaveRequestResponseDTO submitLeaveRequest(
            StudentLeaveRequestDTO request,
            String email) {

        // 1. Find logged-in user
        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        // 2. Find the student's profile
        Student student = studentRepository.findByUser(user)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Student profile not found"));

        // 3. Validate leave dates
        if (request.getToDate().isBefore(request.getFromDate())) {
            throw new IllegalArgumentException(
                    "To date cannot be before from date");
        }

        // 4. Create leave request
        LeaveRequest leaveRequest = LeaveRequest.builder()
                .student(student)
                .fromDate(request.getFromDate())
                .toDate(request.getToDate())
                .reason(request.getReason().trim())
                .status(LeaveStatus.PENDING)
                .build();

        // 5. Save to database
        LeaveRequest savedRequest =
                leaveRequestRepository.save(leaveRequest);

        // 6. Convert saved entity into response DTO
        return LeaveRequestResponseDTO.builder()
                .leaveRequestId(savedRequest.getLeaveRequestId())
                .fromDate(savedRequest.getFromDate())
                .toDate(savedRequest.getToDate())
                .reason(savedRequest.getReason())
                .status(savedRequest.getStatus().name())
                .appliedAt(savedRequest.getAppliedAt())
                .approvedByName(null)
                .approvedAt(null)
                .remarks(null)
                .build();
    }
}
