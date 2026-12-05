package com.campussync.controller;

import com.campussync.dto.request.AdminClassTeacherAssignmentRequestDTO;
import com.campussync.dto.response.AdminClassTeacherAssignmentResponseDTO;
import com.campussync.service.ClassTeacherAssignmentService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/class-teacher-assignments")
@RequiredArgsConstructor
public class AdminClassTeacherAssignmentController {

    private final ClassTeacherAssignmentService assignmentService;

    @PostMapping
    @PreAuthorize("hasAuthority('CLASS_TEACHER_ASSIGN')")
    public ResponseEntity<AdminClassTeacherAssignmentResponseDTO> createAssignment(
            @Valid @RequestBody AdminClassTeacherAssignmentRequestDTO request,
            Authentication authentication) {

        return ResponseEntity.status(HttpStatus.CREATED).body(
                assignmentService.createAssignment(
                        request, authentication.getName()));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('CLASS_TEACHER_VIEW')")
    public ResponseEntity<List<AdminClassTeacherAssignmentResponseDTO>>
    getAllAssignments() {

        return ResponseEntity.ok(assignmentService.getAllAssignments());
    }

    @GetMapping("/{assignmentId}")
    @PreAuthorize("hasAuthority('CLASS_TEACHER_VIEW')")
    public ResponseEntity<AdminClassTeacherAssignmentResponseDTO> getAssignment(
            @PathVariable Long assignmentId) {

        return ResponseEntity.ok(
                assignmentService.getAssignmentById(assignmentId));
    }

    @PutMapping("/{assignmentId}")
    @PreAuthorize("hasAuthority('CLASS_TEACHER_UPDATE')")
    public ResponseEntity<AdminClassTeacherAssignmentResponseDTO> updateAssignment(
            @PathVariable Long assignmentId,
            @Valid @RequestBody AdminClassTeacherAssignmentRequestDTO request,
            Authentication authentication) {

        return ResponseEntity.ok(
                assignmentService.updateAssignment(
                        assignmentId, request, authentication.getName()));
    }

    @PatchMapping("/{assignmentId}/deactivate")
    @PreAuthorize("hasAuthority('CLASS_TEACHER_UPDATE')")
    public ResponseEntity<AdminClassTeacherAssignmentResponseDTO>
    deactivateAssignment(
            @PathVariable Long assignmentId,
            Authentication authentication) {

        return ResponseEntity.ok(
                assignmentService.deactivateAssignment(
                        assignmentId, authentication.getName()));
    }
}
