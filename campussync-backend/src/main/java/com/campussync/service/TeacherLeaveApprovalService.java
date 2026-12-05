package com.campussync.service;

import com.campussync.dto.request.TeacherLeaveDecisionRequestDTO;
import com.campussync.dto.response.TeacherLeaveRequestResponseDTO;

import com.campussync.entity.*;
import com.campussync.enums.LeaveStatus;

import com.campussync.repository.*;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional
public class TeacherLeaveApprovalService {

    private final TeacherRepository teacherRepository;
    private final ClassTeacherAssignmentRepository classTeacherAssignmentRepository;
    private final CourseEnrollmentRepository courseEnrollmentRepository;
    private final LeaveRequestRepository leaveRequestRepository;

    // Find the authenticated teacher.
    private Teacher findAuthenticatedTeacher(String email) {

        Teacher teacher = teacherRepository.findByUserEmail(email)
                .orElseThrow(() ->
                        new EntityNotFoundException("Teacher account not found"));

        if (!Boolean.TRUE.equals(teacher.getUser().getActive())) {
            throw new AccessDeniedException("Teacher account is inactive");
        }

        return teacher;
    }

    // Find the student's active enrollment.
    private CourseEnrollment findActiveEnrollment(Student student) {

        return courseEnrollmentRepository
                .findByStudentAndActiveTrue(student)
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Student active course enrollment not found"));
    }

    // Check whether the student belongs to this teacher's assigned class.
    private void verifyTeacherOwnsStudentClass(
            Teacher teacher,
            Student student) {

        CourseEnrollment enrollment = findActiveEnrollment(student);

        List<ClassTeacherAssignment> assignments =
                classTeacherAssignmentRepository
                        .findByTeacherAndActiveTrue(teacher);

        boolean assigned = assignments.stream().anyMatch(assignment ->

                Objects.equals(
                        assignment.getCourse().getCourseId(),
                        enrollment.getCourse().getCourseId())

                && Objects.equals(
                        assignment.getSemester().getSemesterId(),
                        enrollment.getSemester().getSemesterId())

                && Objects.equals(
                        assignment.getAcademicYear().getAcademicYearId(),
                        enrollment.getAcademicYear().getAcademicYearId())

                && Objects.equals(
                        assignment.getDivision(),
                        enrollment.getDivision())
        );

        if (!assigned) {
            throw new AccessDeniedException(
                    "You are not the class teacher of this student");
        }
    }

    // Get pending leave requests for all assigned classes.
    @Transactional(readOnly = true)
    public List<TeacherLeaveRequestResponseDTO> getPendingLeaveRequests(
            String teacherEmail) {

        Teacher teacher = findAuthenticatedTeacher(teacherEmail);

        List<ClassTeacherAssignment> assignments =
                classTeacherAssignmentRepository
                        .findByTeacherAndActiveTrue(teacher);

        if (assignments.isEmpty()) {
            return List.of();
        }

        Map<Long, Student> students = new LinkedHashMap<>();

        for (ClassTeacherAssignment assignment : assignments) {

            List<CourseEnrollment> enrollments =
                    courseEnrollmentRepository
                            .findByCourseAndSemesterAndAcademicYearAndDivisionAndActiveTrue(
                                    assignment.getCourse(),
                                    assignment.getSemester(),
                                    assignment.getAcademicYear(),
                                    assignment.getDivision()
                            );

            for (CourseEnrollment enrollment : enrollments) {
                Student student = enrollment.getStudent();
                students.put(student.getStudentId(), student);
            }
        }

        if (students.isEmpty()) {
            return List.of();
        }

        List<LeaveRequest> requests =
                leaveRequestRepository
                        .findByStudentInAndStatusOrderByAppliedAtDesc(
                                new ArrayList<>(students.values()),
                                LeaveStatus.PENDING
                        );

        return requests.stream()
                .map(this::mapToResponse)
                .toList();
    }

    // View one leave request belonging to an assigned class.
    @Transactional(readOnly = true)
    public TeacherLeaveRequestResponseDTO getLeaveRequestById(
            Long leaveRequestId,
            String teacherEmail) {

        Teacher teacher = findAuthenticatedTeacher(teacherEmail);

        LeaveRequest request = leaveRequestRepository.findById(leaveRequestId)
                .orElseThrow(() ->
                        new EntityNotFoundException("Leave request not found"));

        verifyTeacherOwnsStudentClass(teacher, request.getStudent());

        return mapToResponse(request);
    }

    // Approve or reject a pending leave request.
    public TeacherLeaveRequestResponseDTO decideLeaveRequest(
            Long leaveRequestId,
            TeacherLeaveDecisionRequestDTO requestDTO,
            String teacherEmail) {

        Teacher teacher = findAuthenticatedTeacher(teacherEmail);

        LeaveRequest leaveRequest =
                leaveRequestRepository.findById(leaveRequestId)
                        .orElseThrow(() ->
                                new EntityNotFoundException(
                                        "Leave request not found"));

        // Validate class-teacher ownership.
        verifyTeacherOwnsStudentClass(
                teacher,
                leaveRequest.getStudent()
        );

        // Only pending requests can be decided.
        if (leaveRequest.getStatus() != LeaveStatus.PENDING) {
            throw new IllegalArgumentException(
                    "This leave request has already been processed");
        }

        LeaveStatus decision = requestDTO.getDecision();

        if (decision != LeaveStatus.APPROVED
                && decision != LeaveStatus.REJECTED) {

            throw new IllegalArgumentException(
                    "Teacher can only approve or reject leave requests");
        }

        leaveRequest.setStatus(decision);
        leaveRequest.setApprovedBy(teacher);
        leaveRequest.setApprovedAt(LocalDateTime.now());
        leaveRequest.setRemarks(requestDTO.getRemarks().trim());

        LeaveRequest savedRequest =
                leaveRequestRepository.save(leaveRequest);

        return mapToResponse(savedRequest);
    }

    // Convert entity to response DTO.
    private TeacherLeaveRequestResponseDTO mapToResponse(
            LeaveRequest request) {

        Student student = request.getStudent();

        CourseEnrollment enrollment = findActiveEnrollment(student);

        Teacher approvedBy = request.getApprovedBy();

        String approvedByName = approvedBy == null
                ? null
                : approvedBy.getUser().getFirstName()
                    + " " + approvedBy.getUser().getLastName();

        return TeacherLeaveRequestResponseDTO.builder()
                .leaveRequestId(request.getLeaveRequestId())
                .studentId(student.getStudentId())
                .studentName(
                        student.getUser().getFirstName()
                                + " " + student.getUser().getLastName())
                .rollNumber(student.getRollNumber())
                .registrationNumber(student.getRegistrationNumber())
                .studentEmail(student.getUser().getEmail())
                .courseId(enrollment.getCourse().getCourseId())
                .courseName(enrollment.getCourse().getCourseName())
                .semesterId(enrollment.getSemester().getSemesterId())
                .semesterName(enrollment.getSemester().getSemesterName())
                .academicYearId(
                        enrollment.getAcademicYear().getAcademicYearId())
                .academicYearName(enrollment.getAcademicYear().getName())
                .division(enrollment.getDivision())
                .fromDate(request.getFromDate())
                .toDate(request.getToDate())
                .reason(request.getReason())
                .status(request.getStatus())
                .appliedAt(request.getAppliedAt())
                .approvedAt(request.getApprovedAt())
                .remarks(request.getRemarks())
                .approvedByTeacherId(
                        approvedBy == null ? null : approvedBy.getTeacherId())
                .approvedByTeacherName(approvedByName)
                .build();
    }
}
