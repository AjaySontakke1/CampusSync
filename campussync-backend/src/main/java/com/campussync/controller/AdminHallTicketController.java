package com.campussync.controller;

import com.campussync.dto.response.HallTicketResponseDTO;
import com.campussync.service.HallTicketService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/hall-tickets")
@RequiredArgsConstructor
public class AdminHallTicketController {

    private final HallTicketService hallTicketService;

    @PostMapping("/generate/{sessionId}")
    @PreAuthorize("hasAuthority('EXAM_SESSION_MANAGE')")
    public ResponseEntity<List<HallTicketResponseDTO>> generateHallTickets(
            @PathVariable Long sessionId) {

        List<HallTicketResponseDTO> response =
                hallTicketService.generateHallTicketsForSession(sessionId);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(response);
    }

    @GetMapping("/session/{sessionId}")
    @PreAuthorize("hasAuthority('EXAM_SESSION_VIEW')")
    public ResponseEntity<List<HallTicketResponseDTO>> getHallTickets(
            @PathVariable Long sessionId) {

        return ResponseEntity.ok(
                hallTicketService.getHallTicketsBySession(sessionId));
    }

    @PutMapping("/{hallTicketId}/publish")
    @PreAuthorize("hasAuthority('EXAM_SESSION_MANAGE')")
    public ResponseEntity<HallTicketResponseDTO> publishHallTicket(
            @PathVariable Long hallTicketId) {

        return ResponseEntity.ok(
                hallTicketService.publishHallTicket(hallTicketId));
    }

    @PutMapping("/session/{sessionId}/publish")
    @PreAuthorize("hasAuthority('EXAM_SESSION_MANAGE')")
    public ResponseEntity<Integer> publishAllHallTickets(
            @PathVariable Long sessionId) {

        return ResponseEntity.ok(
                hallTicketService.publishAllHallTickets(sessionId));
    }
}
