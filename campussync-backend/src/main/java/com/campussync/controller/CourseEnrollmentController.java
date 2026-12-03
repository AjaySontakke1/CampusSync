package com.campussync.controller;

import com.campussync.dto.request.CourseEnrollmentRequest;
import com.campussync.dto.response.CourseEnrollmentResponse;
import com.campussync.service.CourseEnrollmentService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/enrollments")
@RequiredArgsConstructor
public class CourseEnrollmentController {

    private final CourseEnrollmentService enrollmentService;

    // 1. Create Enrollment
    @PreAuthorize("hasAuthority('ENROLLMENT_CREATE')")
    @PostMapping
    public ResponseEntity<CourseEnrollmentResponse> createEnrollment(
            @Valid @RequestBody CourseEnrollmentRequest request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(enrollmentService.createEnrollment(request));
    }

    // 2. Get All Active Enrollments
    @PreAuthorize("hasAuthority('ENROLLMENT_VIEW')")
    @GetMapping
    public ResponseEntity<List<CourseEnrollmentResponse>> getAllEnrollments() {

        return ResponseEntity.ok(
                enrollmentService.getAllEnrollments());
    }

    // 3. Get Enrollment By ID
    @PreAuthorize("hasAuthority('ENROLLMENT_VIEW')")
    @GetMapping("/{enrollmentId}")
    public ResponseEntity<CourseEnrollmentResponse> getEnrollmentById(
            @PathVariable Long enrollmentId) {

        return ResponseEntity.ok(
                enrollmentService.getEnrollmentById(enrollmentId));
    }

    // 4. Filter Enrollments By Class
    @PreAuthorize("hasAuthority('ENROLLMENT_VIEW')")
    @GetMapping("/class")
    public ResponseEntity<List<CourseEnrollmentResponse>> getClassEnrollments(
            @RequestParam Long courseId,
            @RequestParam Long semesterId,
            @RequestParam Long academicYearId,
            @RequestParam String division) {

        return ResponseEntity.ok(
                enrollmentService.getClassEnrollments(
                        courseId,
                        semesterId,
                        academicYearId,
                        division));
    }

    // 5. Update Enrollment
    @PreAuthorize("hasAuthority('ENROLLMENT_UPDATE')")
    @PutMapping("/{enrollmentId}")
    public ResponseEntity<CourseEnrollmentResponse> updateEnrollment(
            @PathVariable Long enrollmentId,
            @Valid @RequestBody CourseEnrollmentRequest request) {

        return ResponseEntity.ok(
                enrollmentService.updateEnrollment(enrollmentId, request));
    }

    // 6. Deactivate Enrollment
    @PreAuthorize("hasAuthority('ENROLLMENT_DEACTIVATE')")
    @DeleteMapping("/{enrollmentId}")
    public ResponseEntity<Void> deactivateEnrollment(
            @PathVariable Long enrollmentId) {

        enrollmentService.deactivateEnrollment(enrollmentId);

        return ResponseEntity.noContent().build();
    }
}
