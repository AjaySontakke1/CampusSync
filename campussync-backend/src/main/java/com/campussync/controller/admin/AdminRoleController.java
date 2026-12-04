package com.campussync.controller.admin;

import com.campussync.dto.request.AdminRoleRequestDTO;
import com.campussync.dto.request.AdminRoleUpdateRequestDTO;
import com.campussync.dto.response.AdminRoleResponseDTO;
import com.campussync.dto.response.AdminUserResponseDTO;
import com.campussync.dto.response.PermissionResponseDTO;
import com.campussync.service.RoleAdministrationService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/roles")
@RequiredArgsConstructor
public class AdminRoleController {

    private final RoleAdministrationService roleAdministrationService;

    @PostMapping
    @PreAuthorize("hasAuthority('ROLE_CREATE')")
    public ResponseEntity<AdminRoleResponseDTO> createCustomRole(
            @Valid @RequestBody AdminRoleRequestDTO request,
            Authentication authentication) {

        AdminRoleResponseDTO response = roleAdministrationService.createCustomRole(
                request,
                authentication.getName()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    @PreAuthorize("hasAuthority('ROLE_VIEW')")
    public ResponseEntity<List<AdminRoleResponseDTO>> getAllRoles() {
        return ResponseEntity.ok(roleAdministrationService.getAllRoles());
    }

    @GetMapping("/permissions")
    @PreAuthorize("hasAnyAuthority('ROLE_VIEW', 'PERMISSION_ASSIGN')")
    public ResponseEntity<List<PermissionResponseDTO>> getAllPermissions() {
        return ResponseEntity.ok(roleAdministrationService.getAllPermissions());
    }

    @GetMapping("/{roleId}")
    @PreAuthorize("hasAuthority('ROLE_VIEW')")
    public ResponseEntity<AdminRoleResponseDTO> getRoleById(@PathVariable Long roleId) {
        return ResponseEntity.ok(roleAdministrationService.getRoleById(roleId));
    }

    @PutMapping("/{roleId}")
    @PreAuthorize("hasAuthority('ROLE_UPDATE')")
    public ResponseEntity<AdminRoleResponseDTO> updateCustomRole(
            @PathVariable Long roleId,
            @Valid @RequestBody AdminRoleUpdateRequestDTO request,
            Authentication authentication) {

        return ResponseEntity.ok(
                roleAdministrationService.updateCustomRole(roleId, request, authentication.getName())
        );
    }

    @PostMapping("/{roleId}/permissions/{permissionId}")
    @PreAuthorize("hasAuthority('PERMISSION_ASSIGN')")
    public ResponseEntity<AdminRoleResponseDTO> assignPermissionToRole(
            @PathVariable Long roleId,
            @PathVariable Long permissionId,
            Authentication authentication) {

        return ResponseEntity.ok(
                roleAdministrationService.assignPermissionToRole(
                        roleId,
                        permissionId,
                        authentication.getName()
                )
        );
    }

    @DeleteMapping("/{roleId}/permissions/{permissionId}")
    @PreAuthorize("hasAuthority('PERMISSION_ASSIGN')")
    public ResponseEntity<AdminRoleResponseDTO> removePermissionFromRole(
            @PathVariable Long roleId,
            @PathVariable Long permissionId,
            Authentication authentication) {

        return ResponseEntity.ok(
                roleAdministrationService.removePermissionFromRole(
                        roleId,
                        permissionId,
                        authentication.getName()
                )
        );
    }

    @PostMapping("/{roleId}/users/{userId}")
    @PreAuthorize("hasAuthority('ROLE_ASSIGN')")
    public ResponseEntity<AdminUserResponseDTO> assignRoleToUser(
            @PathVariable Long roleId,
            @PathVariable Long userId,
            Authentication authentication) {

        return ResponseEntity.ok(
                roleAdministrationService.assignRoleToUser(
                        roleId,
                        userId,
                        authentication.getName()
                )
        );
    }

    @DeleteMapping("/{roleId}/users/{userId}")
    @PreAuthorize("hasAuthority('ROLE_ASSIGN')")
    public ResponseEntity<AdminUserResponseDTO> revokeRoleFromUser(
            @PathVariable Long roleId,
            @PathVariable Long userId,
            Authentication authentication) {

        return ResponseEntity.ok(
                roleAdministrationService.revokeRoleFromUser(
                        roleId,
                        userId,
                        authentication.getName()
                )
        );
    }
}
