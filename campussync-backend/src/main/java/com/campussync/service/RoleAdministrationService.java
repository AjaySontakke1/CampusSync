package com.campussync.service;

import com.campussync.dto.request.AdminRoleRequestDTO;
import com.campussync.dto.request.AdminRoleUpdateRequestDTO;
import com.campussync.dto.response.AdminRoleResponseDTO;
import com.campussync.dto.response.AdminUserResponseDTO;
import com.campussync.dto.response.PermissionResponseDTO;
import com.campussync.entity.Permission;
import com.campussync.entity.RolePermission;
import com.campussync.entity.SystemRole;
import com.campussync.entity.User;
import com.campussync.entity.UserRole;
import com.campussync.repository.PermissionRepository;
import com.campussync.repository.RolePermissionRepository;
import com.campussync.repository.SystemRoleRepository;
import com.campussync.repository.UserRepository;
import com.campussync.repository.UserRoleRepository;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional
public class RoleAdministrationService {

    private static final String SUPER_ADMIN_CODE = "SUPER_ADMIN";
    private static final Set<String> NON_ASSIGNABLE_ROLES = Set.of(
            "SUPER_ADMIN",
            "STUDENT",
            "PARENT"
    );

    private final SystemRoleRepository systemRoleRepository;
    private final PermissionRepository permissionRepository;
    private final RolePermissionRepository rolePermissionRepository;
    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;

    public AdminRoleResponseDTO createCustomRole(AdminRoleRequestDTO request, String adminEmail) {
        verifySuperAdminActor(adminEmail);

        String normalizedCode = request.getRoleCode().trim().toUpperCase();
        if (AuthorizationSeedService.isPredefinedRole(normalizedCode)) {
            throw new IllegalArgumentException("Predefined role code cannot be reused: " + normalizedCode);
        }
        if (systemRoleRepository.existsByRoleCode(normalizedCode)) {
            throw new IllegalArgumentException("Role already exists with code: " + normalizedCode);
        }

        SystemRole role = SystemRole.builder()
                .roleCode(normalizedCode)
                .roleName(request.getRoleName().trim())
                .description(cleanText(request.getDescription()))
                .active(true)
                .systemRole(false)
                .build();

        return toRoleDto(systemRoleRepository.save(role));
    }

    @Transactional(readOnly = true)
    public List<AdminRoleResponseDTO> getAllRoles() {
        return systemRoleRepository.findAll().stream()
                .map(this::toRoleDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public AdminRoleResponseDTO getRoleById(Long roleId) {
        return toRoleDto(findRole(roleId));
    }

    @Transactional(readOnly = true)
    public List<PermissionResponseDTO> getAllPermissions() {
        return permissionRepository.findAll().stream()
                .map(this::toPermissionDto)
                .toList();
    }

    public AdminRoleResponseDTO updateCustomRole(
            Long roleId,
            AdminRoleUpdateRequestDTO request,
            String adminEmail) {

        verifySuperAdminActor(adminEmail);
        SystemRole role = requireEditableCustomRole(roleId);

        role.setRoleName(request.getRoleName().trim());
        role.setDescription(cleanText(request.getDescription()));
        if (request.getActive() != null) {
            role.setActive(request.getActive());
        }

        return toRoleDto(systemRoleRepository.save(role));
    }

    public AdminRoleResponseDTO assignPermissionToRole(
            Long roleId,
            Long permissionId,
            String adminEmail) {

        verifySuperAdminActor(adminEmail);
        SystemRole role = requireEditableCustomRole(roleId);
        if (!role.isActive()) {
            throw new IllegalArgumentException("Permissions cannot be added to an inactive role");
        }

        Permission permission = findPermission(permissionId);
        if (!permission.isActive()) {
            throw new IllegalArgumentException("Inactive permissions cannot be assigned");
        }
        if (rolePermissionRepository.existsByRoleAndPermission(role, permission)) {
            throw new IllegalArgumentException("Role already has this permission");
        }

        RolePermission link = RolePermission.builder()
                .role(role)
                .permission(permission)
                .build();
        rolePermissionRepository.save(link);

        return toRoleDto(role);
    }

    public AdminRoleResponseDTO removePermissionFromRole(
            Long roleId,
            Long permissionId,
            String adminEmail) {

        verifySuperAdminActor(adminEmail);
        SystemRole role = requireEditableCustomRole(roleId);
        Permission permission = findPermission(permissionId);

        RolePermission link = rolePermissionRepository.findByRoleAndPermission(role, permission)
                .orElseThrow(() -> new EntityNotFoundException("Permission mapping not found for role"));

        rolePermissionRepository.delete(link);
        return toRoleDto(role);
    }

    public AdminUserResponseDTO assignRoleToUser(Long roleId, Long userId, String adminEmail) {
        User actingAdmin = verifySuperAdminActor(adminEmail);
        User targetUser = findUser(userId);
        if (!Boolean.TRUE.equals(targetUser.getActive())) {
            throw new IllegalArgumentException("Cannot assign a role to an inactive user");
        }

        SystemRole role = findRole(roleId);
        if (!role.isActive()) {
            throw new IllegalArgumentException("Cannot assign an inactive role");
        }
        if (NON_ASSIGNABLE_ROLES.contains(role.getRoleCode())) {
            throw new IllegalArgumentException("Role cannot be assigned via this endpoint: " + role.getRoleCode());
        }

        UserRole existing = userRoleRepository.findByUserAndRole(targetUser, role).orElse(null);
        if (existing != null) {
            if (existing.isActive()) {
                throw new IllegalArgumentException("User already holds this role");
            }
            existing.setActive(true);
            existing.setAssignedBy(actingAdmin);
            existing.setAssignedAt(LocalDateTime.now());
            userRoleRepository.save(existing);
        } else {
            UserRole created = UserRole.builder()
                    .user(targetUser)
                    .role(role)
                    .active(true)
                    .assignedBy(actingAdmin)
                    .assignedAt(LocalDateTime.now())
                    .build();
            userRoleRepository.save(created);
        }

        return toUserDto(targetUser);
    }

    public AdminUserResponseDTO revokeRoleFromUser(Long roleId, Long userId, String adminEmail) {
        verifySuperAdminActor(adminEmail);
        User targetUser = findUser(userId);
        SystemRole role = findRole(roleId);

        if (NON_ASSIGNABLE_ROLES.contains(role.getRoleCode())) {
            throw new IllegalArgumentException("Role cannot be revoked via this endpoint: " + role.getRoleCode());
        }

        UserRole assignment = userRoleRepository.findByUserAndRole(targetUser, role)
                .orElseThrow(() -> new EntityNotFoundException("User does not have this role assigned"));
        if (!assignment.isActive()) {
            throw new IllegalArgumentException("Role is already inactive for this user");
        }

        assignment.setActive(false);
        userRoleRepository.save(assignment);

        return toUserDto(targetUser);
    }

    private User verifySuperAdminActor(String adminEmail) {
        User actor = userRepository.findByEmail(adminEmail)
                .orElseThrow(() -> new EntityNotFoundException("Authenticated admin not found"));

        if (!Boolean.TRUE.equals(actor.getActive())) {
            throw new AccessDeniedException("Authenticated admin account is inactive");
        }

        boolean hasActiveSuperAdmin = userRoleRepository.findByUserAndActiveTrue(actor).stream()
                .map(UserRole::getRole)
                .anyMatch(r -> r != null && r.isActive() && SUPER_ADMIN_CODE.equals(r.getRoleCode()));

        if (!hasActiveSuperAdmin) {
            throw new AccessDeniedException("Only an active Super Admin can manage roles and permissions");
        }
        return actor;
    }

    private SystemRole requireEditableCustomRole(Long roleId) {
        SystemRole role = findRole(roleId);
        if (isSystemProtected(role)) {
            throw new IllegalArgumentException("Predefined system role cannot be modified: " + role.getRoleCode());
        }
        return role;
    }

    private boolean isSystemProtected(SystemRole role) {
        return role.isSystemRole() || AuthorizationSeedService.isPredefinedRole(role.getRoleCode());
    }

    private SystemRole findRole(Long roleId) {
        return systemRoleRepository.findById(roleId)
                .orElseThrow(() -> new EntityNotFoundException("System role not found: " + roleId));
    }

    private Permission findPermission(Long permissionId) {
        return permissionRepository.findById(permissionId)
                .orElseThrow(() -> new EntityNotFoundException("Permission not found: " + permissionId));
    }

    private User findUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User not found: " + userId));
    }

    private String cleanText(String text) {
        if (text == null) {
            return null;
        }
        String trimmed = text.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private AdminRoleResponseDTO toRoleDto(SystemRole role) {
        List<String> permissionCodes = rolePermissionRepository.findByRole(role).stream()
                .map(RolePermission::getPermission)
                .filter(p -> p != null && p.isActive())
                .map(Permission::getPermissionCode)
                .sorted()
                .toList();

        return AdminRoleResponseDTO.builder()
                .roleId(role.getRoleId())
                .roleCode(role.getRoleCode())
                .roleName(role.getRoleName())
                .description(role.getDescription())
                .active(role.isActive())
                .systemRole(isSystemProtected(role))
                .permissions(permissionCodes)
                .build();
    }

    private PermissionResponseDTO toPermissionDto(Permission permission) {
        return PermissionResponseDTO.builder()
                .permissionId(permission.getPermissionId())
                .permissionCode(permission.getPermissionCode())
                .permissionName(permission.getPermissionName())
                .module(permission.getModule())
                .description(permission.getDescription())
                .active(permission.isActive())
                .build();
    }

    private AdminUserResponseDTO toUserDto(User user) {
        List<String> roles = userRoleRepository.findByUserAndActiveTrue(user).stream()
                .map(UserRole::getRole)
                .filter(r -> r != null && r.isActive())
                .map(SystemRole::getRoleCode)
                .sorted()
                .toList();

        return AdminUserResponseDTO.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .legacyRole(user.getRole())
                .roles(roles)
                .active(Boolean.TRUE.equals(user.getActive()))
                .emailVerified(user.isEmailVerified())
                .passwordSet(user.getPassword() != null && !user.getPassword().isBlank())
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .build();
    }
}
