package com.campussync.controller;

import com.campussync.dto.request.TeacherLeaveDecisionRequestDTO;
import com.campussync.dto.response.TeacherLeaveRequestResponseDTO;
import com.campussync.service.TeacherLeaveApprovalService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/teacher/leave-requests")
@RequiredArgsConstructor
public class TeacherLeaveApprovalController {

    private final TeacherLeaveApprovalService leaveApprovalService;

    @GetMapping
    @PreAuthorize("hasAuthority('TEACHER_LEAVE_VIEW')")
    public ResponseEntity<List<TeacherLeaveRequestResponseDTO>>
    getPendingLeaveRequests(Authentication authentication) {

        return ResponseEntity.ok(
                leaveApprovalService.getPendingLeaveRequests(
                        authentication.getName()));
    }

    @GetMapping("/{leaveRequestId}")
    @PreAuthorize("hasAuthority('TEACHER_LEAVE_VIEW')")
    public ResponseEntity<TeacherLeaveRequestResponseDTO> getLeaveRequest(
            @PathVariable Long leaveRequestId,
            Authentication authentication) {

        return ResponseEntity.ok(
                leaveApprovalService.getLeaveRequestById(
                        leaveRequestId,
                        authentication.getName()));
    }

    @PutMapping("/{leaveRequestId}/decision")
    @PreAuthorize("hasAuthority('TEACHER_LEAVE_DECIDE')")
    public ResponseEntity<TeacherLeaveRequestResponseDTO> decideLeaveRequest(
            @PathVariable Long leaveRequestId,
            @Valid @RequestBody TeacherLeaveDecisionRequestDTO request,
            Authentication authentication) {

        return ResponseEntity.ok(
                leaveApprovalService.decideLeaveRequest(
                        leaveRequestId,
                        request,
                        authentication.getName()));
    }
}
