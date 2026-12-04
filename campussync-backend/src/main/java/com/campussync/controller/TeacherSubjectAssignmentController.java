package com.campussync.controller;

import com.campussync.dto.response.TeacherSubjectAssignmentResponse;
import com.campussync.service.TeacherSubjectAssignmentService;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/teacher/assignments")
@RequiredArgsConstructor
public class TeacherSubjectAssignmentController {

    private final TeacherSubjectAssignmentService assignmentService;

    // GET LOGGED-IN TEACHER'S ASSIGNMENTS
    @GetMapping("/my")
    @PreAuthorize("hasAuthority('TEACHER_MY_ASSIGNMENTS_VIEW')")
    public ResponseEntity<List<TeacherSubjectAssignmentResponse>>
            getMyAssignments(Authentication authentication) {

        String teacherEmail = authentication.getName();

        List<TeacherSubjectAssignmentResponse> assignments =
                assignmentService.getMyAssignments(teacherEmail);

        return ResponseEntity.ok(assignments);
    }
}
