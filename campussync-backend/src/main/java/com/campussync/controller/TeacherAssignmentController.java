package com.campussync.controller;

import com.campussync.dto.TeacherAssignmentRequestDTO;
import com.campussync.dto.TeacherAssignmentResponseDTO;
import com.campussync.service.TeacherAssignmentService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/teacher/assignments")
@RequiredArgsConstructor
public class TeacherAssignmentController {

    private final TeacherAssignmentService teacherAssignmentService;

    // CREATE ASSIGNMENT
    @PostMapping
    @PreAuthorize("hasAuthority('ASSIGNMENT_CREATE')")
    public ResponseEntity<TeacherAssignmentResponseDTO> createAssignment(
            @Valid @RequestBody TeacherAssignmentRequestDTO request,
            Authentication authentication) {

        TeacherAssignmentResponseDTO response =
                teacherAssignmentService.createAssignment(
                        request,
                        authentication.getName()
                );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(response);
    }

    // GET MY ASSIGNMENTS
    @GetMapping
    @PreAuthorize("hasAuthority('ASSIGNMENT_VIEW')")
    public ResponseEntity<List<TeacherAssignmentResponseDTO>>
    getMyAssignments(Authentication authentication) {

        return ResponseEntity.ok(
                teacherAssignmentService.getMyAssignments(
                        authentication.getName()
                )
        );
    }

    // GET MY ASSIGNMENT BY ID
    @GetMapping("/{assignmentId}")
    @PreAuthorize("hasAuthority('ASSIGNMENT_VIEW')")
    public ResponseEntity<TeacherAssignmentResponseDTO>
    getMyAssignmentById(
            @PathVariable Long assignmentId,
            Authentication authentication) {

        return ResponseEntity.ok(
                teacherAssignmentService.getMyAssignmentById(
                        assignmentId,
                        authentication.getName()
                )
        );
    }

    // UPDATE ASSIGNMENT
    @PutMapping("/{assignmentId}")
    @PreAuthorize("hasAuthority('ASSIGNMENT_UPDATE')")
    public ResponseEntity<TeacherAssignmentResponseDTO> updateAssignment(
            @PathVariable Long assignmentId,
            @Valid @RequestBody TeacherAssignmentRequestDTO request,
            Authentication authentication) {

        return ResponseEntity.ok(
                teacherAssignmentService.updateAssignment(
                        assignmentId,
                        request,
                        authentication.getName()
                )
        );
    }

    // DEACTIVATE ASSIGNMENT
    @PatchMapping("/{assignmentId}/deactivate")
    @PreAuthorize("hasAuthority('ASSIGNMENT_UPDATE')")
    public ResponseEntity<Void> deactivateAssignment(
            @PathVariable Long assignmentId,
            Authentication authentication) {

        teacherAssignmentService.deactivateAssignment(
                assignmentId,
                authentication.getName()
        );

        return ResponseEntity.noContent().build();
    }
}
