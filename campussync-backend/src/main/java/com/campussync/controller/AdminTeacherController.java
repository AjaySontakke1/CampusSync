package com.campussync.controller;

import com.campussync.dto.request.AdminTeacherCreateRequestDTO;
import com.campussync.dto.request.AdminTeacherUpdateRequestDTO;
import com.campussync.dto.response.AdminTeacherResponseDTO;
import com.campussync.service.TeacherService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/teachers")
@RequiredArgsConstructor
public class AdminTeacherController {

    private final TeacherService teacherService;

    @PostMapping
    @PreAuthorize("hasAuthority('TEACHER_CREATE')")
    public ResponseEntity<AdminTeacherResponseDTO> createTeacher(
            @Valid @RequestBody AdminTeacherCreateRequestDTO request,
            Authentication authentication) {

        AdminTeacherResponseDTO response =
                teacherService.createTeacher(
                        request,
                        authentication.getName()
                );

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    @PreAuthorize("hasAuthority('TEACHER_VIEW')")
    public ResponseEntity<List<AdminTeacherResponseDTO>> getAllTeachers() {

        return ResponseEntity.ok(teacherService.getAllTeachers());
    }

    @GetMapping("/{teacherId}")
    @PreAuthorize("hasAuthority('TEACHER_VIEW')")
    public ResponseEntity<AdminTeacherResponseDTO> getTeacherById(
            @PathVariable Long teacherId) {

        return ResponseEntity.ok(
                teacherService.getTeacherById(teacherId)
        );
    }

    @PutMapping("/{teacherId}")
    @PreAuthorize("hasAuthority('TEACHER_UPDATE')")
    public ResponseEntity<AdminTeacherResponseDTO> updateTeacher(
            @PathVariable Long teacherId,
            @Valid @RequestBody AdminTeacherUpdateRequestDTO request) {

        return ResponseEntity.ok(
                teacherService.updateTeacher(teacherId, request)
        );
    }

    @PatchMapping("/{teacherId}/deactivate")
    @PreAuthorize("hasAuthority('TEACHER_UPDATE')")
    public ResponseEntity<AdminTeacherResponseDTO> deactivateTeacher(
            @PathVariable Long teacherId) {

        return ResponseEntity.ok(
                teacherService.deactivateTeacher(teacherId)
        );
    }

    @PatchMapping("/{teacherId}/reactivate")
    @PreAuthorize("hasAuthority('TEACHER_UPDATE')")
    public ResponseEntity<AdminTeacherResponseDTO> reactivateTeacher(
            @PathVariable Long teacherId,
            Authentication authentication) {

        return ResponseEntity.ok(
                teacherService.reactivateTeacher(
                        teacherId,
                        authentication.getName()
                )
        );
    }
}
