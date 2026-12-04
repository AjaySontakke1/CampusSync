package com.campussync.controller.admin;

import com.campussync.dto.request.AdminUserRequestDTO;
import com.campussync.dto.request.AdminUserUpdateRequestDTO;
import com.campussync.dto.response.AdminUserResponseDTO;
import com.campussync.service.UserAdministrationService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
public class AdminUserController {

    private final UserAdministrationService userAdministrationService;

    // 1. Create Staff User and Send Password Setup Link
    @PostMapping
    @PreAuthorize("hasAuthority('USER_CREATE')")
    public ResponseEntity<AdminUserResponseDTO> createUser(
            @Valid @RequestBody AdminUserRequestDTO request,
            Authentication authentication) {

        AdminUserResponseDTO response = userAdministrationService.createUser(
                request,
                authentication.getName()
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // 2. Get All Users
    @GetMapping
    @PreAuthorize("hasAuthority('USER_VIEW')")
    public ResponseEntity<List<AdminUserResponseDTO>> getAllUsers() {
        return ResponseEntity.ok(userAdministrationService.getAllUsers());
    }

    // 3. Get User By ID
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('USER_VIEW')")
    public ResponseEntity<AdminUserResponseDTO> getUserById(
            @PathVariable Long id) {

        return ResponseEntity.ok(userAdministrationService.getUserById(id));
    }

    // 4. Update User Details
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('USER_UPDATE')")
    public ResponseEntity<AdminUserResponseDTO> updateUser(
            @PathVariable Long id,
            @Valid @RequestBody AdminUserUpdateRequestDTO request) {

        return ResponseEntity.ok(
                userAdministrationService.updateUser(id, request)
        );
    }

    // 5. Deactivate User
    @PatchMapping("/{id}/deactivate")
    @PreAuthorize("hasAuthority('USER_DEACTIVATE')")
    public ResponseEntity<AdminUserResponseDTO> deactivateUser(
            @PathVariable Long id,
            Authentication authentication) {

        return ResponseEntity.ok(
                userAdministrationService.deactivateUser(
                        id,
                        authentication.getName()
                )
        );
    }
}
