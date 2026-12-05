package com.campussync.controller.admin;

import com.campussync.dto.request.AdminStudentCreateRequestDTO;
import com.campussync.dto.request.AdminStudentUpdateRequestDTO;
import com.campussync.dto.response.AdminStudentResponseDTO;
import com.campussync.service.AdminStudentService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/students")
@RequiredArgsConstructor
public class AdminStudentController {

    private final AdminStudentService adminStudentService;

    @PostMapping
    @PreAuthorize("hasAuthority('STUDENT_CREATE')")
    public ResponseEntity<AdminStudentResponseDTO> createStudent(
            @Valid @RequestBody AdminStudentCreateRequestDTO request,
            Authentication authentication) {

        AdminStudentResponseDTO response = adminStudentService.createStudent(
                request,
                authentication.getName()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    @PreAuthorize("hasAuthority('STUDENT_VIEW')")
    public ResponseEntity<List<AdminStudentResponseDTO>> getAllStudents() {
        return ResponseEntity.ok(adminStudentService.getAllStudents());
    }

    @GetMapping("/{studentId}")
    @PreAuthorize("hasAuthority('STUDENT_VIEW')")
    public ResponseEntity<AdminStudentResponseDTO> getStudentById(
            @PathVariable Long studentId) {

        return ResponseEntity.ok(adminStudentService.getStudentById(studentId));
    }

    @PutMapping("/{studentId}")
    @PreAuthorize("hasAuthority('STUDENT_UPDATE')")
    public ResponseEntity<AdminStudentResponseDTO> updateStudent(
            @PathVariable Long studentId,
            @Valid @RequestBody AdminStudentUpdateRequestDTO request) {

        return ResponseEntity.ok(adminStudentService.updateStudent(studentId, request));
    }

    @PatchMapping("/{studentId}/deactivate")
    @PreAuthorize("hasAuthority('STUDENT_UPDATE')")
    public ResponseEntity<AdminStudentResponseDTO> deactivateStudent(
            @PathVariable Long studentId) {

        return ResponseEntity.ok(adminStudentService.deactivateStudent(studentId));
    }

    @PatchMapping("/{studentId}/reactivate")
    @PreAuthorize("hasAuthority('STUDENT_UPDATE')")
    public ResponseEntity<AdminStudentResponseDTO> reactivateStudent(
            @PathVariable Long studentId,
            Authentication authentication) {

        return ResponseEntity.ok(
                adminStudentService.reactivateStudent(studentId, authentication.getName())
        );
    }
}
