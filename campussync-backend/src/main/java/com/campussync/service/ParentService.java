package com.campussync.service;

import com.campussync.dto.AnnouncementResponseDTO;
import com.campussync.dto.AssignmentProgressDTO;
import com.campussync.dto.AssignmentResponseDTO;
import com.campussync.dto.AttendanceRecordDTO;
import com.campussync.dto.AttendanceResponseDTO;
import com.campussync.dto.ExamResultResponseDTO;
import com.campussync.dto.FeeResponseDTO;
import com.campussync.dto.LeaveRequestResponseDTO;
import com.campussync.dto.LectureNoteResponseDTO;
import com.campussync.dto.StudentResponseDTO;
import com.campussync.dto.TimetableResponseDTO;
import com.campussync.entity.Announcement;
import com.campussync.entity.Assignment;
import com.campussync.entity.AssignmentSubmission;
import com.campussync.entity.Attendance;
import com.campussync.entity.CourseEnrollment;
import com.campussync.entity.ExamResult;
import com.campussync.entity.Fee;
import com.campussync.entity.LeaveRequest;
import com.campussync.entity.LectureNote;
import com.campussync.entity.Parent;
import com.campussync.entity.Payment;
import com.campussync.entity.Student;
import com.campussync.entity.Timetable;
import com.campussync.entity.User;
import com.campussync.enums.AttendanceStatus;
import com.campussync.enums.PaymentStatus;
import com.campussync.repository.AnnouncementRepository;
import com.campussync.repository.AssignmentRepository;
import com.campussync.repository.AssignmentSubmissionRepository;
import com.campussync.repository.AttendanceRepository;
import com.campussync.repository.CourseEnrollmentRepository;
import com.campussync.repository.ExamResultRepository;
import com.campussync.repository.FeeRepository;
import com.campussync.repository.LeaveRequestRepository;
import com.campussync.repository.LectureNoteRepository;
import com.campussync.repository.ParentRepository;
import com.campussync.repository.PaymentRepository;
import com.campussync.repository.StudentRepository;
import com.campussync.repository.TimetableRepository;
import com.campussync.repository.UserRepository;
import com.campussync.dto.ParentStudentLinkResponse;
import com.campussync.dto.request.ParentRequest;
import com.campussync.dto.response.FeeConcessionResponseDTO;
import com.campussync.dto.response.ParentChildFeeDetailsResponseDTO;
import com.campussync.dto.response.ParentResponse;
import com.campussync.dto.response.PaymentHistoryResponseDTO;
import com.campussync.dto.response.StudentFeeDetailsResponseDTO;
import com.campussync.dto.response.TuitionPaymentDetailsResponseDTO;
import com.campussync.dto.response.TuitionPaymentReceiptResponseDTO;
import com.campussync.enums.Role;
import com.campussync.exception.ResourceNotFoundException;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class ParentService {

    private final UserRepository userRepository;
    private final ParentRepository parentRepository;
    private final StudentRepository studentRepository;
    private final AttendanceRepository attendanceRepository;
    private final ExamResultRepository examResultRepository;
    private final FeeRepository feeRepository;
    private final CourseEnrollmentRepository courseEnrollmentRepository;
    private final AssignmentRepository assignmentRepository;
    private final AssignmentSubmissionRepository assignmentSubmissionRepository;
    private final LectureNoteRepository lectureNoteRepository;
    private final TimetableRepository timetableRepository;
    private final AnnouncementRepository announcementRepository;
    private final LeaveRequestRepository leaveRequestRepository;
    private final PaymentRepository paymentRepository;
    private final FeeConcessionService feeConcessionService;

    @Transactional(readOnly = true)
    public List<StudentResponseDTO> getMyStudents(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Parent parent = parentRepository.findByUser(user)
                .orElseThrow(() -> new RuntimeException("Parent not found"));

        List<Student> students = studentRepository.findByParent(parent);

        return students.stream()
                .map(student -> StudentResponseDTO.builder()
                        .id(student.getStudentId())
                        .firstName(student.getUser().getFirstName())
                        .lastName(student.getUser().getLastName())
                        .email(student.getUser().getEmail())
                        .build())
                .toList();
    }

    @Transactional(readOnly = true)
    public StudentResponseDTO getMyStudent(String email, Long studentId) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Parent parent = parentRepository.findByUser(user)
                .orElseThrow(() -> new RuntimeException("Parent not found"));

        Student student = studentRepository
                .findByStudentIdAndParent(studentId, parent)
                .orElseThrow(() -> new RuntimeException("Student not found"));

        return StudentResponseDTO.builder()
                .id(student.getStudentId())
                .firstName(student.getUser().getFirstName())
                .lastName(student.getUser().getLastName())
                .email(student.getUser().getEmail())
                .build();
    }

    @Transactional(readOnly = true)
    public AttendanceResponseDTO getChildAttendance(String email, Long studentId) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Parent parent = parentRepository.findByUser(user)
                .orElseThrow(() -> new RuntimeException("Parent not found"));

        Student student = studentRepository
                .findByStudentIdAndParent(studentId, parent)
                .orElseThrow(() -> new RuntimeException("Student not found"));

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
    public List<ExamResultResponseDTO> getChildExamResults(
            String email,
            Long studentId) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Parent parent = parentRepository.findByUser(user)
                .orElseThrow(() -> new RuntimeException("Parent not found"));

        Student student = studentRepository
                .findByStudentIdAndParent(studentId, parent)
                .orElseThrow(() -> new RuntimeException("Student not found"));

        List<ExamResult> results =
                examResultRepository.findByStudentAndPublishedTrue(student);

        return results.stream()
                .map(result -> ExamResultResponseDTO.builder()
                        .resultId(result.getResultId())
                        .examTitle(result.getExam() != null ? result.getExam().getTitle() : null)
                        .examType(result.getExam() != null && result.getExam().getExamType() != null ? result.getExam().getExamType().name() : null)
                        .subjectName(
                                result.getExam() != null && result.getExam().getSubject() != null
                                        ? result.getExam().getSubject().getSubjectName()
                                        : null
                        )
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
    public List<FeeResponseDTO> getChildFees(
            String email,
            Long studentId) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Parent parent = parentRepository.findByUser(user)
                .orElseThrow(() -> new RuntimeException("Parent not found"));

        Student student = studentRepository
                .findByStudentIdAndParent(studentId, parent)
                .orElseThrow(() -> new RuntimeException("Student not found"));

        List<Fee> fees = feeRepository.findByStudent(student);

        return fees.stream()
                .map(fee -> FeeResponseDTO.builder()
                        .feeId(fee.getFeeId())
                        .courseName(
                                fee.getCourse() != null
                                        ? fee.getCourse().getCourseName()
                                        : null
                        )
                        .semesterName(
                                fee.getSemester() != null
                                        ? fee.getSemester().getSemesterName()
                                        : null
                        )
                        .academicYear(
                                fee.getAcademicYear() != null
                                        ? fee.getAcademicYear().getName()
                                        : null
                        )
                        .totalAmount(fee.getTotalAmount())
                        .paidAmount(fee.getPaidAmount())
                        .remainingAmount(fee.getRemainingAmount())
                        .dueDate(fee.getDueDate())
                        .status(fee.getStatus().name())
                        .build())
                .toList();
    }

    @Transactional(readOnly = true)
    public List<FeeConcessionResponseDTO> getChildConcessionRequests(
            String email,
            Long studentId) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Parent parent = parentRepository.findByUser(user)
                .orElseThrow(() -> new ResourceNotFoundException("Parent not found"));

        Student student = studentRepository
                .findByStudentIdAndParent(studentId, parent)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));

        return feeConcessionService.getRequestsByStudent(student);
    }

    @Transactional(readOnly = true)
    public CourseEnrollment getActiveEnrollment(
            String email,
            Long studentId) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Parent parent = parentRepository.findByUser(user)
                .orElseThrow(() -> new RuntimeException("Parent not found"));

        Student student = studentRepository
                .findByStudentIdAndParent(studentId, parent)
                .orElseThrow(() -> new RuntimeException("Student not found"));

        return courseEnrollmentRepository
                .findByStudentAndActiveTrue(student)
                .orElseThrow(() ->
                        new RuntimeException("Active enrollment not found"));
    }

    @Transactional(readOnly = true)
    public List<AssignmentResponseDTO> getChildAssignments(
            String email,
            Long studentId) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Parent parent = parentRepository.findByUser(user)
                .orElseThrow(() -> new RuntimeException("Parent not found"));

        Student student = studentRepository
                .findByStudentIdAndParent(studentId, parent)
                .orElseThrow(() -> new RuntimeException("Student not found"));

        CourseEnrollment enrollment = courseEnrollmentRepository
                .findByStudentAndActiveTrue(student)
                .orElseThrow(() ->
                        new RuntimeException("Active enrollment not found"));

        List<Assignment> assignments =
                assignmentRepository.findByCourseAndSemesterAndAcademicYear(
                        enrollment.getCourse(),
                        enrollment.getSemester(),
                        enrollment.getAcademicYear()
                );

        return assignments.stream()
                .map(assignment -> AssignmentResponseDTO.builder()
                        .assignmentId(assignment.getAssignmentId())
                        .title(assignment.getTitle())
                        .description(assignment.getDescription())
                        .subjectName(
                                assignment.getSubject() != null
                                        ? assignment.getSubject().getSubjectName()
                                        : null
                        )
                        .teacherName(
                                assignment.getTeacher() != null && assignment.getTeacher().getUser() != null
                                        ? assignment.getTeacher().getUser().getFirstName()
                                        : null
                        )
                        .assignedDate(assignment.getAssignedDate())
                        .dueDate(assignment.getDueDate())
                        .attachmentUrl(assignment.getAttachmentUrl())
                        .active(assignment.isActive())
                        .build())
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AssignmentProgressDTO> getChildAssignmentProgress(
            String email,
            Long studentId) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Parent parent = parentRepository.findByUser(user)
                .orElseThrow(() -> new RuntimeException("Parent not found"));

        Student student = studentRepository
                .findByStudentIdAndParent(studentId, parent)
                .orElseThrow(() -> new RuntimeException("Student not found"));

        CourseEnrollment enrollment = courseEnrollmentRepository
                .findByStudentAndActiveTrue(student)
                .orElseThrow(() ->
                        new RuntimeException("Active enrollment not found"));

        List<Assignment> assignments =
                assignmentRepository.findByCourseAndSemesterAndAcademicYear(
                        enrollment.getCourse(),
                        enrollment.getSemester(),
                        enrollment.getAcademicYear()
                );

        List<AssignmentSubmission> submissions =
                assignmentSubmissionRepository.findByStudent(student);

        return assignments.stream()
                .map(assignment -> {

                    AssignmentSubmission submission = submissions.stream()
                            .filter(s -> s.getAssignment().getAssignmentId()
                                    .equals(assignment.getAssignmentId()))
                            .findFirst()
                            .orElse(null);

                    return AssignmentProgressDTO.builder()
                            .assignmentId(assignment.getAssignmentId())
                            .title(assignment.getTitle())
                            .description(assignment.getDescription())
                            .subjectName(
                                    assignment.getSubject() != null
                                            ? assignment.getSubject().getSubjectName()
                                            : null
                            )
                            .teacherName(
                                    assignment.getTeacher() != null
                                            && assignment.getTeacher().getUser() != null
                                            ? assignment.getTeacher()
                                                    .getUser()
                                                    .getFirstName()
                                            : null
                            )
                            .assignedDate(assignment.getAssignedDate())
                            .dueDate(assignment.getDueDate())
                            .attachmentUrl(assignment.getAttachmentUrl())
                            .active(assignment.isActive())

                            .submissionId(
                                    submission != null
                                            ? submission.getSubmissionId()
                                            : null
                            )
                            .submissionDate(
                                    submission != null
                                            ? submission.getSubmissionDate()
                                            : null
                            )
                            .fileUrl(
                                    submission != null
                                            ? submission.getFileUrl()
                                            : null
                            )
                            .submissionStatus(
                                    submission != null
                                            ? submission.getStatus().name()
                                            : null
                            )
                            .marks(
                                    submission != null
                                            ? submission.getMarks()
                                            : null
                            )
                            .feedback(
                                    submission != null
                                            ? submission.getFeedback()
                                            : null
                            )
                            .build();
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public List<LectureNoteResponseDTO> getChildLectureNotes(
            String email,
            Long studentId) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Parent parent = parentRepository.findByUser(user)
                .orElseThrow(() -> new RuntimeException("Parent not found"));

        Student student = studentRepository
                .findByStudentIdAndParent(studentId, parent)
                .orElseThrow(() -> new RuntimeException("Student not found"));

        CourseEnrollment enrollment = courseEnrollmentRepository
                .findByStudentAndActiveTrue(student)
                .orElseThrow(() ->
                        new RuntimeException("Active enrollment not found"));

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
                        .subjectName(
                                note.getSubject() != null
                                        ? note.getSubject().getSubjectName()
                                        : null
                        )
                        .teacherName(
                                note.getTeacher() != null
                                        && note.getTeacher().getUser() != null
                                        ? note.getTeacher()
                                                .getUser()
                                                .getFirstName()
                                        : null
                        )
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
    public List<TimetableResponseDTO> getChildTimetable(
            String email,
            Long studentId) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Parent parent = parentRepository.findByUser(user)
                .orElseThrow(() -> new RuntimeException("Parent not found"));

        Student student = studentRepository
                .findByStudentIdAndParent(studentId, parent)
                .orElseThrow(() -> new RuntimeException("Student not found"));

        CourseEnrollment enrollment = courseEnrollmentRepository
                .findByStudentAndActiveTrue(student)
                .orElseThrow(() ->
                        new RuntimeException("Active enrollment not found"));

        List<Timetable> timetableList = timetableRepository
                .findByCourseAndSemesterOrderByDayOfWeekAscStartTimeAsc(
                        enrollment.getCourse(),
                        enrollment.getSemester()
                );

        return timetableList.stream()
                .map(slot -> TimetableResponseDTO.builder()
                        .timetableId(slot.getTimetableId())
                        .subjectName(
                                slot.getSubject() != null
                                        ? slot.getSubject().getSubjectName()
                                        : null
                        )
                        .teacherName(
                                slot.getTeacher() != null && slot.getTeacher().getUser() != null
                                        ? slot.getTeacher().getUser().getFirstName()
                                        : null
                        )
                        .dayOfWeek(slot.getDayOfWeek())
                        .startTime(slot.getStartTime())
                        .endTime(slot.getEndTime())
                        .roomNumber(slot.getRoomNumber())
                        .division(slot.getDivision())
                        .build())
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AnnouncementResponseDTO> getActiveAnnouncements(String email) {
        userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        List<Announcement> announcements =
                announcementRepository.findByActiveTrueOrderByCreatedAtDesc();

        return announcements.stream()
                .map(a -> AnnouncementResponseDTO.builder()
                        .announcementId(a.getAnnouncementId())
                        .title(a.getTitle())
                        .message(a.getMessage())
                        .priority(a.getPriority() != null ? a.getPriority().name() : null)
                        .createdAt(a.getCreatedAt())
                        .expiresAt(a.getExpiresAt())
                        .build())
                .toList();
    }

    @Transactional(readOnly = true)
    public List<LeaveRequestResponseDTO> getChildLeaveRequests(
            String email,
            Long studentId) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Parent parent = parentRepository.findByUser(user)
                .orElseThrow(() -> new RuntimeException("Parent not found"));

        Student student = studentRepository
                .findByStudentIdAndParent(studentId, parent)
                .orElseThrow(() -> new RuntimeException("Student not found"));

        List<LeaveRequest> leaveRequests =
                leaveRequestRepository.findByStudentOrderByAppliedAtDesc(student);

        return leaveRequests.stream()
                .map(lr -> LeaveRequestResponseDTO.builder()
                        .leaveRequestId(lr.getLeaveRequestId())
                        .fromDate(lr.getFromDate())
                        .toDate(lr.getToDate())
                        .reason(lr.getReason())
                        .status(lr.getStatus() != null ? lr.getStatus().name() : null)
                        .appliedAt(lr.getAppliedAt())
                        .approvedByName(
                                lr.getApprovedBy() != null && lr.getApprovedBy().getUser() != null
                                        ? lr.getApprovedBy().getUser().getFirstName()
                                        : null
                        )
                        .approvedAt(lr.getApprovedAt())
                        .remarks(lr.getRemarks())
                        .build())
                .toList();
    }

    // CREATE PARENT
    public ParentResponse createParent(ParentRequest request) {

        // 1. Find existing User account
        User user = userRepository.findById(request.getUserId())
                .orElseThrow(() ->
                        new EntityNotFoundException("User not found"));

        // 2. Check User role
        if (user.getRole() != Role.PARENT) {
            throw new IllegalArgumentException(
                    "Selected user does not have PARENT role");
        }

        // 3. Check User account status
        if (!Boolean.TRUE.equals(user.getActive())) {
            throw new IllegalArgumentException(
                    "Cannot create profile for an inactive user");
        }

        // 4. Check whether Parent profile already exists
        if (parentRepository.existsByUserEmail(user.getEmail())) {
            throw new IllegalArgumentException(
                    "Parent profile already exists for this user");
        }

        // 5. Create Parent entity
        Parent parent = Parent.builder()
                .user(user)
                .firstName(request.getFirstName().trim())
                .lastName(request.getLastName().trim())
                .fatherName(request.getFatherName())
                .motherName(request.getMotherName())
                .phone(request.getPhone())
                .address(request.getAddress())
                .occupation(request.getOccupation())
                .build();

        // 6. Save Parent
        Parent savedParent = parentRepository.save(parent);

        // 7. Return Response DTO
        return mapToResponse(savedParent);
    }

    // GET ALL PARENTS
    @Transactional(readOnly = true)
    public List<ParentResponse> getAllParents() {

        return parentRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // GET PARENT BY ID
    @Transactional(readOnly = true)
    public ParentResponse getParentById(Long parentId) {

        Parent parent = parentRepository.findById(parentId)
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Parent not found with ID: " + parentId));

        return mapToResponse(parent);
    }

    // UPDATE PARENT
    public ParentResponse updateParent(
            Long parentId,
            ParentRequest request) {

        // 1. Find existing parent
        Parent parent = parentRepository.findById(parentId)
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Parent not found with ID: " + parentId));

        // 2. Verify that the request belongs to the same User
        if (!parent.getUser().getId().equals(request.getUserId())) {
            throw new IllegalArgumentException(
                    "Cannot change the associated user account");
        }

        // 3. Update parent information
        parent.setFirstName(request.getFirstName().trim());
        parent.setLastName(request.getLastName().trim());
        parent.setFatherName(request.getFatherName());
        parent.setMotherName(request.getMotherName());
        parent.setPhone(request.getPhone());
        parent.setAddress(request.getAddress());
        parent.setOccupation(request.getOccupation());

        // 4. Save updated parent
        Parent updatedParent = parentRepository.save(parent);

        // 5. Return updated response
        return mapToResponse(updatedParent);
    }

    // LINK STUDENT TO PARENT
    @Transactional
    public ParentStudentLinkResponse linkStudentToParent(
            Long parentId, Long studentId) {

        // 1. Find Parent
        Parent parent = parentRepository.findById(parentId)
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Parent not found with ID: " + parentId));

        // 2. Check Parent account is active
        if (!Boolean.TRUE.equals(parent.getUser().getActive())) {
            throw new IllegalArgumentException(
                    "Cannot link an inactive parent");
        }

        // 3. Find Student
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Student not found with ID: " + studentId));

        // 4. Prevent duplicate linking
        if (student.getParent() != null) {

            if (student.getParent().getParentId().equals(parentId)) {
                throw new IllegalArgumentException(
                        "Student is already linked to this parent");
            }

            throw new IllegalArgumentException(
                    "Student already has another parent. Use the change-parent operation.");
        }

        // 5. Set relationship on owning side
        student.setParent(parent);

        // 6. Save Student
        Student savedStudent = studentRepository.save(student);

        // 7. Return DTO
        return ParentStudentLinkResponse.builder()
                .studentId(savedStudent.getStudentId())
                .studentName(
                        savedStudent.getUser().getFirstName() + " " +
                        savedStudent.getUser().getLastName())
                .rollNumber(savedStudent.getRollNumber())
                .parentId(parent.getParentId())
                .parentName(parent.getFirstName() + " " +
                            parent.getLastName())
                .parentEmail(parent.getUser().getEmail())
                .build();
    }

    // CHANGE STUDENT'S PARENT
    @Transactional
    public ParentStudentLinkResponse changeStudentParent(
            Long studentId, Long newParentId) {

        // 1. Find Student
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Student not found with ID: " + studentId));

        // 2. Find new Parent
        Parent newParent = parentRepository.findById(newParentId)
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Parent not found with ID: " + newParentId));

        // 3. Check new Parent account is active
        if (!Boolean.TRUE.equals(newParent.getUser().getActive())) {
            throw new IllegalArgumentException(
                    "Cannot assign an inactive parent");
        }

        // 4. Check if already linked to this Parent
        if (student.getParent() != null &&
                student.getParent().getParentId().equals(newParentId)) {

            throw new IllegalArgumentException(
                    "Student is already linked to this parent");
        }

        // 5. Change relationship
        student.setParent(newParent);

        // 6. Save Student
        Student savedStudent = studentRepository.save(student);

        // 7. Return response
        return ParentStudentLinkResponse.builder()
                .studentId(savedStudent.getStudentId())
                .studentName(
                        savedStudent.getUser().getFirstName() + " " +
                        savedStudent.getUser().getLastName())
                .rollNumber(savedStudent.getRollNumber())
                .parentId(newParent.getParentId())
                .parentName(
                        newParent.getFirstName() + " " +
                        newParent.getLastName())
                .parentEmail(newParent.getUser().getEmail())
                .build();
    }

    // UNLINK STUDENT FROM PARENT
    @Transactional
    public void unlinkStudentFromParent(Long studentId) {

        // 1. Find Student
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Student not found with ID: " + studentId));

        // 2. Check whether Parent is linked
        if (student.getParent() == null) {
            throw new IllegalArgumentException(
                    "Student does not have a linked parent");
        }

        // 3. Remove relationship
        student.setParent(null);

        // 4. Save Student
        studentRepository.save(student);
    }

    // ENTITY TO RESPONSE DTO
    private ParentResponse mapToResponse(Parent parent) {

        User user = parent.getUser();

        int totalStudents = parent.getStudents() == null
                ? 0
                : parent.getStudents().size();

        return ParentResponse.builder()
                .parentId(parent.getParentId())
                .userId(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .active(user.getActive())
                .firstName(parent.getFirstName())
                .lastName(parent.getLastName())
                .fatherName(parent.getFatherName())
                .motherName(parent.getMotherName())
                .phone(parent.getPhone())
                .address(parent.getAddress())
                .occupation(parent.getOccupation())
                .totalStudents(totalStudents)
                .build();
    }

    @Transactional(readOnly = true)
    public List<ParentChildFeeDetailsResponseDTO> getMyChildrenFeeDetails(
            String email) {

        // 1. Find parent using logged-in user's email
        Parent parent = parentRepository.findByUserEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Parent not found"));

        // 2. Get only children linked to this parent
        List<Student> children = parent.getStudents();

        if (children == null) {
            return List.of();
        }

        // 3. Prepare response for each child
        return children.stream()
                .map(student -> {

                    // 4. Find this child's fee records
                    List<StudentFeeDetailsResponseDTO> feeDetails =
                            feeRepository.findByStudent(student)
                                    .stream()
                                    .map(fee -> {

                                        // 5. Get payment history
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

                                        // 6. Build fee details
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

                    // 7. Return child with fee details
                    return ParentChildFeeDetailsResponseDTO.builder()
                            .studentId(student.getStudentId())
                            .studentName(
                                    student.getUser().getFirstName() + " " +
                                    student.getUser().getLastName()
                            )
                            .registrationNumber(student.getRegistrationNumber())
                            .feeDetails(feeDetails)
                            .build();
                })
                .toList();
    }

    // Get tuition payment history of a linked child
    @Transactional(readOnly = true)
    public List<TuitionPaymentDetailsResponseDTO> getChildTuitionPaymentHistory(
            String email,
            Long studentId) {

        // Find payments only when the child is linked to this parent
        List<Payment> payments = paymentRepository
                .findByFee_Student_StudentIdAndFee_Student_Parent_User_EmailOrderByPaymentDateDesc(
                        studentId,
                        email
                );

        return payments.stream()
                .map(this::mapToTuitionPaymentDetails)
                .toList();
    }

    // Get one tuition payment belonging to a linked child
    @Transactional(readOnly = true)
    public TuitionPaymentDetailsResponseDTO getChildTuitionPaymentDetails(
            String email,
            Long studentId,
            Long paymentId) {

        Payment payment = paymentRepository
                .findByPaymentIdAndFee_Student_StudentIdAndFee_Student_Parent_User_Email(
                        paymentId,
                        studentId,
                        email
                )
                .orElseThrow(() ->
                        new ResourceNotFoundException("Payment not found"));

        return mapToTuitionPaymentDetails(payment);
    }

    // Get receipt of a successful payment belonging to a linked child
    @Transactional(readOnly = true)
    public TuitionPaymentReceiptResponseDTO getChildTuitionPaymentReceipt(
            String email,
            Long studentId,
            Long paymentId) {

        Payment payment = paymentRepository
                .findByPaymentIdAndFee_Student_StudentIdAndFee_Student_Parent_User_Email(
                        paymentId,
                        studentId,
                        email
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
}
