package com.campussync.controller;

import com.campussync.dto.AttendanceResponse;
import com.campussync.dto.AttendanceStudentResponse;
import com.campussync.dto.AttendanceSummaryResponse;
import com.campussync.dto.BulkAttendanceRequest;
import com.campussync.dto.MarkAttendanceRequest;
import com.campussync.dto.UpdateAttendanceRequest;
import com.campussync.entity.Attendance;
import com.campussync.service.TeacherAttendanceService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/teacher/attendance")
public class TeacherAttendanceController {

    private final TeacherAttendanceService attendanceService;

    public TeacherAttendanceController(
            TeacherAttendanceService attendanceService) {
        this.attendanceService = attendanceService;
    }

    @PostMapping
    @PreAuthorize("hasAuthority('ATTENDANCE_MARK')")
    public ResponseEntity<AttendanceResponse> markAttendance(
            @Valid @RequestBody MarkAttendanceRequest request,
            Authentication authentication) {

        Attendance attendance = attendanceService.markAttendance(
                authentication.getName(), request);

        AttendanceResponse response = AttendanceResponse.builder()
                .attendanceId(attendance.getAttendanceId())
                .studentId(attendance.getStudent().getStudentId())
                .subjectId(attendance.getSubject().getSubjectId())
                .teacherId(attendance.getTeacher().getTeacherId())
                .academicYearId(
                        attendance.getAcademicYear().getAcademicYearId())
                .attendanceDate(attendance.getAttendanceDate())
                .status(attendance.getStatus())
                .remarks(attendance.getRemarks())
                .build();

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    @PreAuthorize("hasAuthority('ATTENDANCE_VIEW')")
    public ResponseEntity<List<AttendanceResponse>> getAttendanceByDate(
            @RequestParam LocalDate date,
            Authentication authentication) {

        List<AttendanceResponse> attendance =
                attendanceService.getAttendanceByDate(
                        authentication.getName(), date);

        return ResponseEntity.ok(attendance);
    }

    @GetMapping("/subject/{subjectId}")
    @PreAuthorize("hasAuthority('ATTENDANCE_VIEW')")
    public ResponseEntity<List<AttendanceResponse>> getAttendanceBySubject(
            @PathVariable Long subjectId,
            @RequestParam LocalDate date,
            Authentication authentication) {

        List<AttendanceResponse> attendance =
                attendanceService.getAttendanceBySubject(
                        authentication.getName(), subjectId, date);

        return ResponseEntity.ok(attendance);
    }

    @GetMapping("/summary")
    @PreAuthorize("hasAuthority('ATTENDANCE_VIEW')")
    public ResponseEntity<AttendanceSummaryResponse> getAttendanceSummary(
            @RequestParam Long subjectId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate date,
            Authentication authentication) {

        AttendanceSummaryResponse summary =
                attendanceService.getAttendanceSummary(
                        authentication.getName(),
                        subjectId,
                        date
                );

        return ResponseEntity.ok(summary);
    }

    @PutMapping("/{attendanceId}")
    @PreAuthorize("hasAuthority('ATTENDANCE_UPDATE')")
    public ResponseEntity<AttendanceResponse> updateAttendance(
            @PathVariable Long attendanceId,
            @Valid @RequestBody UpdateAttendanceRequest request,
            Authentication authentication) {

        Attendance attendance = attendanceService.updateAttendance(
                authentication.getName(),
                attendanceId,
                request
        );

        AttendanceResponse response = AttendanceResponse.builder()
                .attendanceId(attendance.getAttendanceId())
                .studentId(attendance.getStudent().getStudentId())
                .subjectId(attendance.getSubject().getSubjectId())
                .teacherId(attendance.getTeacher().getTeacherId())
                .academicYearId(attendance.getAcademicYear().getAcademicYearId())
                .attendanceDate(attendance.getAttendanceDate())
                .status(attendance.getStatus())
                .remarks(attendance.getRemarks())
                .build();

        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{attendanceId}")
    @PreAuthorize("hasAuthority('ATTENDANCE_DELETE')")
    public ResponseEntity<Void> deleteAttendance(
            @PathVariable Long attendanceId,
            Authentication authentication) {

        attendanceService.deleteAttendance(
                authentication.getName(),
                attendanceId
        );

        return ResponseEntity.noContent().build();
    }

    @GetMapping("/students")
    @PreAuthorize("hasAuthority('ATTENDANCE_MARK')")
    public ResponseEntity<List<AttendanceStudentResponse>> getStudentsForAttendance(
            @RequestParam Long assignmentId,
            Authentication authentication) {

        List<AttendanceStudentResponse> students =
                attendanceService.getStudentsForAttendance(
                        authentication.getName(),
                        assignmentId
                );

        return ResponseEntity.ok(students);
    }

    @PostMapping("/bulk")
    @PreAuthorize("hasAuthority('ATTENDANCE_MARK')")
    public ResponseEntity<List<AttendanceResponse>> markBulkAttendance(
            @Valid @RequestBody BulkAttendanceRequest request,
            Authentication authentication) {

        List<AttendanceResponse> response =
                attendanceService.markBulkAttendance(
                        authentication.getName(), request);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(response);
    }
}
