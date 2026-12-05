package com.campussync.service;

import com.campussync.dto.TeacherAssignmentRequestDTO;
import com.campussync.dto.TeacherAssignmentResponseDTO;
import com.campussync.entity.Assignment;
import com.campussync.entity.Teacher;
import com.campussync.entity.TeacherSubjectAssignment;
import com.campussync.repository.AssignmentRepository;
import com.campussync.repository.TeacherRepository;
import com.campussync.repository.TeacherSubjectAssignmentRepository;

import jakarta.persistence.EntityNotFoundException;

import lombok.RequiredArgsConstructor;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class TeacherAssignmentService {

    private final AssignmentRepository assignmentRepository;
    private final TeacherRepository teacherRepository;
    private final TeacherSubjectAssignmentRepository
            teacherSubjectAssignmentRepository;

    // CREATE ASSIGNMENT
    public TeacherAssignmentResponseDTO createAssignment(
            TeacherAssignmentRequestDTO request,
            String teacherEmail) {

        Teacher teacher = getTeacher(teacherEmail);

        TeacherSubjectAssignment teacherSubjectAssignment =
                getTeacherSubjectAssignment(
                        request.getTeacherSubjectAssignmentId(),
                        teacher
                );

        validateDates(request);

        Assignment assignment = Assignment.builder()
                .title(request.getTitle().trim())
                .description(request.getDescription())
                .subject(teacherSubjectAssignment.getSubject())
                .teacher(teacher)
                .course(teacherSubjectAssignment.getCourse())
                .semester(teacherSubjectAssignment.getSemester())
                .academicYear(teacherSubjectAssignment.getAcademicYear())
                .division(teacherSubjectAssignment.getDivision())
                .assignedDate(request.getAssignedDate())
                .dueDate(request.getDueDate())
                .maxMarks(request.getMaxMarks())
                .attachmentUrl(request.getAttachmentUrl())
                .active(true)
                .build();

        Assignment saved = assignmentRepository.save(assignment);

        return mapToResponse(saved, teacherSubjectAssignment.getAssignmentId());
    }

    // GET MY ACTIVE ASSIGNMENTS
    @Transactional(readOnly = true)
    public List<TeacherAssignmentResponseDTO> getMyAssignments(
            String teacherEmail) {

        Teacher teacher = getTeacher(teacherEmail);

        return assignmentRepository
                .findByTeacherAndActiveTrue(teacher)
                .stream()
                .map(assignment -> mapToResponse(assignment, null))
                .toList();
    }

    // GET ASSIGNMENT BY ID
    @Transactional(readOnly = true)
    public TeacherAssignmentResponseDTO getMyAssignmentById(
            Long assignmentId,
            String teacherEmail) {

        Teacher teacher = getTeacher(teacherEmail);

        Assignment assignment = getOwnedAssignment(
                assignmentId, teacher
        );

        return mapToResponse(assignment, null);
    }

    // UPDATE ASSIGNMENT
    public TeacherAssignmentResponseDTO updateAssignment(
            Long assignmentId,
            TeacherAssignmentRequestDTO request,
            String teacherEmail) {

        Teacher teacher = getTeacher(teacherEmail);

        Assignment assignment = getOwnedAssignment(
                assignmentId, teacher
        );

        TeacherSubjectAssignment teacherSubjectAssignment =
                getTeacherSubjectAssignment(
                        request.getTeacherSubjectAssignmentId(),
                        teacher
                );

        validateDates(request);

        assignment.setTitle(request.getTitle().trim());
        assignment.setDescription(request.getDescription());

        assignment.setSubject(teacherSubjectAssignment.getSubject());
        assignment.setCourse(teacherSubjectAssignment.getCourse());
        assignment.setSemester(teacherSubjectAssignment.getSemester());
        assignment.setAcademicYear(
                teacherSubjectAssignment.getAcademicYear()
        );
        assignment.setDivision(
                teacherSubjectAssignment.getDivision()
        );

        assignment.setAssignedDate(request.getAssignedDate());
        assignment.setDueDate(request.getDueDate());
        assignment.setMaxMarks(request.getMaxMarks());
        assignment.setAttachmentUrl(request.getAttachmentUrl());

        Assignment updated = assignmentRepository.save(assignment);

        return mapToResponse(updated, teacherSubjectAssignment.getAssignmentId());
    }

    // DEACTIVATE ASSIGNMENT
    public void deactivateAssignment(
            Long assignmentId,
            String teacherEmail) {

        Teacher teacher = getTeacher(teacherEmail);

        Assignment assignment = getOwnedAssignment(
                assignmentId, teacher
        );

        assignment.setActive(false);

        assignmentRepository.save(assignment);
    }

    // HELPER: GET TEACHER
    private Teacher getTeacher(String email) {

        return teacherRepository.findByUserEmail(email)
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Teacher profile not found"
                        )
                );
    }

    // HELPER: VERIFY ACTIVE SUBJECT ALLOCATION
    private TeacherSubjectAssignment getTeacherSubjectAssignment(
            Long allocationId,
            Teacher teacher) {

        return teacherSubjectAssignmentRepository
                .findByAssignmentIdAndTeacherAndActiveTrue(
                        allocationId,
                        teacher
                )
                .orElseThrow(() ->
                        new AccessDeniedException(
                                "You are not assigned to this subject allocation"
                        )
                );
    }

    // HELPER: VERIFY ASSIGNMENT OWNERSHIP
    private Assignment getOwnedAssignment(
            Long assignmentId,
            Teacher teacher) {

        Assignment assignment = assignmentRepository
                .findById(assignmentId)
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Assignment not found"
                        )
                );

        if (!assignment.getTeacher().getTeacherId()
                .equals(teacher.getTeacherId())) {

            throw new AccessDeniedException(
                    "You cannot access another teacher's assignment"
            );
        }

        if (!assignment.isActive()) {
            throw new EntityNotFoundException(
                    "Assignment is inactive"
            );
        }

        return assignment;
    }

    // HELPER: DATE VALIDATION
    private void validateDates(
            TeacherAssignmentRequestDTO request) {

        if (request.getDueDate() != null
                && request.getDueDate()
                .isBefore(request.getAssignedDate())) {

            throw new IllegalArgumentException(
                    "Due date cannot be before assigned date"
            );
        }
    }

    // HELPER: ENTITY TO RESPONSE DTO
    private TeacherAssignmentResponseDTO mapToResponse(
            Assignment assignment,
            Long teacherSubjectAssignmentId) {

        return TeacherAssignmentResponseDTO.builder()
                .assignmentId(assignment.getAssignmentId())
                .title(assignment.getTitle())
                .description(assignment.getDescription())
                .teacherSubjectAssignmentId(teacherSubjectAssignmentId)
                .subjectId(assignment.getSubject().getSubjectId())
                .subjectName(assignment.getSubject().getSubjectName())
                .subjectCode(assignment.getSubject().getSubjectCode())
                .courseId(assignment.getCourse().getCourseId())
                .courseName(assignment.getCourse().getCourseName())
                .semesterId(assignment.getSemester().getSemesterId())
                .semesterName(assignment.getSemester().getSemesterName())
                .academicYearId(assignment.getAcademicYear().getAcademicYearId())
                .division(assignment.getDivision())
                .assignedDate(assignment.getAssignedDate())
                .dueDate(assignment.getDueDate())
                .maxMarks(assignment.getMaxMarks())
                .attachmentUrl(assignment.getAttachmentUrl())
                .active(assignment.isActive())
                .build();
    }
}
