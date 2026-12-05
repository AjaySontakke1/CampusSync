package com.campussync.service;

import com.campussync.dto.TeacherGradeSubmissionRequestDTO;
import com.campussync.dto.TeacherSubmissionResponseDTO;

import com.campussync.entity.Assignment;
import com.campussync.entity.AssignmentSubmission;
import com.campussync.entity.Teacher;

import com.campussync.enums.SubmissionStatus;

import com.campussync.repository.AssignmentRepository;
import com.campussync.repository.AssignmentSubmissionRepository;
import com.campussync.repository.TeacherRepository;

import jakarta.persistence.EntityNotFoundException;

import lombok.RequiredArgsConstructor;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class TeacherSubmissionService {

    private final AssignmentRepository assignmentRepository;
    private final AssignmentSubmissionRepository submissionRepository;
    private final TeacherRepository teacherRepository;

    // GET ALL SUBMISSIONS FOR AN ASSIGNMENT
    @Transactional(readOnly = true)
    public List<TeacherSubmissionResponseDTO> getSubmissions(
            Long assignmentId,
            String teacherEmail) {

        Teacher teacher = getTeacher(teacherEmail);

        Assignment assignment = getOwnedAssignment(
                assignmentId, teacher
        );

        return submissionRepository.findByAssignment(assignment)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // GET ONE SUBMISSION
    @Transactional(readOnly = true)
    public TeacherSubmissionResponseDTO getSubmissionById(
            Long assignmentId,
            Long submissionId,
            String teacherEmail) {

        Teacher teacher = getTeacher(teacherEmail);

        Assignment assignment = getOwnedAssignment(
                assignmentId, teacher
        );

        AssignmentSubmission submission = submissionRepository
                .findBySubmissionIdAndAssignment(
                        submissionId, assignment
                )
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Submission not found for this assignment"
                        )
                );

        return mapToResponse(submission);
    }

    // GRADE OR UPDATE A GRADE
    public TeacherSubmissionResponseDTO gradeSubmission(
            Long assignmentId,
            Long submissionId,
            TeacherGradeSubmissionRequestDTO request,
            String teacherEmail) {

        Teacher teacher = getTeacher(teacherEmail);

        Assignment assignment = getOwnedAssignment(
                assignmentId, teacher
        );

        AssignmentSubmission submission = submissionRepository
                .findBySubmissionIdAndAssignment(
                        submissionId, assignment
                )
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Submission not found for this assignment"
                        )
                );

        Integer marks = request.getMarks();

        if (marks > assignment.getMaxMarks()) {
            throw new IllegalArgumentException(
                    "Marks cannot exceed maximum marks: "
                            + assignment.getMaxMarks()
            );
        }

        if (submission.getStatus() == SubmissionStatus.NOT_SUBMITTED) {
            throw new IllegalStateException(
                    "A non-submitted assignment cannot be graded"
            );
        }

        submission.setMarks(marks);
        submission.setFeedback(request.getFeedback());
        submission.setStatus(SubmissionStatus.GRADED);

        AssignmentSubmission saved =
                submissionRepository.save(submission);

        return mapToResponse(saved);
    }

    // HELPER: GET TEACHER FROM AUTHENTICATED EMAIL
    private Teacher getTeacher(String email) {

        return teacherRepository.findByUserEmail(email)
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Teacher profile not found"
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
                    "You cannot access submissions for another teacher's assignment"
            );
        }

        return assignment;
    }

    // HELPER: CONVERT ENTITY TO RESPONSE DTO
    private TeacherSubmissionResponseDTO mapToResponse(
            AssignmentSubmission submission) {

        String studentName =
                submission.getStudent().getUser().getFirstName()
                + " "
                + submission.getStudent().getUser().getLastName();

        return TeacherSubmissionResponseDTO.builder()
                .submissionId(submission.getSubmissionId())
                .assignmentId(
                        submission.getAssignment().getAssignmentId()
                )
                .assignmentTitle(
                        submission.getAssignment().getTitle()
                )
                .maxMarks(
                        submission.getAssignment().getMaxMarks()
                )
                .studentId(
                        submission.getStudent().getStudentId()
                )
                .studentName(studentName)
                .studentEmail(
                        submission.getStudent().getUser().getEmail()
                )
                .submissionDate(submission.getSubmissionDate())
                .fileUrl(submission.getFileUrl())
                .status(
                        submission.getStatus() != null
                                ? submission.getStatus().name()
                                : null
                )
                .marks(submission.getMarks())
                .feedback(submission.getFeedback())
                .build();
    }
}
