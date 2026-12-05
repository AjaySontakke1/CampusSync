package com.campussync.controller;

import com.campussync.dto.TeacherGradeSubmissionRequestDTO;
import com.campussync.dto.TeacherSubmissionResponseDTO;
import com.campussync.service.TeacherSubmissionService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/teacher/assignments/{assignmentId}/submissions")
@RequiredArgsConstructor
public class TeacherSubmissionController {

    private final TeacherSubmissionService teacherSubmissionService;

    // GET ALL SUBMISSIONS
    @GetMapping
    @PreAuthorize("hasAuthority('TEACHER_SUBMISSION_VIEW')")
    public ResponseEntity<List<TeacherSubmissionResponseDTO>>
    getSubmissions(
            @PathVariable Long assignmentId,
            Authentication authentication) {

        return ResponseEntity.ok(
                teacherSubmissionService.getSubmissions(
                        assignmentId,
                        authentication.getName()
                )
        );
    }

    // GET SUBMISSION BY ID
    @GetMapping("/{submissionId}")
    @PreAuthorize("hasAuthority('TEACHER_SUBMISSION_VIEW')")
    public ResponseEntity<TeacherSubmissionResponseDTO>
    getSubmissionById(
            @PathVariable Long assignmentId,
            @PathVariable Long submissionId,
            Authentication authentication) {

        return ResponseEntity.ok(
                teacherSubmissionService.getSubmissionById(
                        assignmentId,
                        submissionId,
                        authentication.getName()
                )
        );
    }

    // GRADE SUBMISSION
    @PutMapping("/{submissionId}/grade")
    @PreAuthorize("hasAuthority('TEACHER_SUBMISSION_GRADE')")
    public ResponseEntity<TeacherSubmissionResponseDTO>
    gradeSubmission(
            @PathVariable Long assignmentId,
            @PathVariable Long submissionId,
            @Valid @RequestBody TeacherGradeSubmissionRequestDTO request,
            Authentication authentication) {

        return ResponseEntity.ok(
                teacherSubmissionService.gradeSubmission(
                        assignmentId,
                        submissionId,
                        request,
                        authentication.getName()
                )
        );
    }
}
