package com.campussync.service;

import com.campussync.dto.request.AdminUserRequestDTO;
import com.campussync.dto.request.AdminUserUpdateRequestDTO;
import com.campussync.dto.response.AdminUserResponseDTO;
import com.campussync.entity.SystemRole;
import com.campussync.entity.User;
import com.campussync.entity.UserRole;
import com.campussync.enums.Role;
import com.campussync.enums.TokenType;
import com.campussync.event.PasswordSetupEmailEvent;
import com.campussync.repository.SystemRoleRepository;
import com.campussync.repository.UserRepository;
import com.campussync.repository.UserRoleRepository;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional
public class UserAdministrationService {

    private static final String SUPER_ADMIN_ROLE_CODE = "SUPER_ADMIN";
    private static final Set<String> NON_STAFF_ROLES = Set.of("STUDENT", "PARENT");

    private final UserRepository userRepository;
    private final SystemRoleRepository systemRoleRepository;
    private final UserRoleRepository userRoleRepository;
    private final VerificationTokenService tokenService;
    private final ApplicationEventPublisher eventPublisher;
    private final RefreshTokenService refreshTokenService;

    public AdminUserResponseDTO createUser(
            AdminUserRequestDTO request,
            String adminEmail) {

        String username = request.getUsername().trim();
        String email = request.getEmail().trim();
        String firstName = request.getFirstName().trim();
        String lastName = request.getLastName().trim();
        String roleCode = request.getRoleCode().trim().toUpperCase();

        if (userRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("Email is already registered");
        }

        if (userRepository.existsByUsername(username)) {
            throw new IllegalArgumentException("Username is already taken");
        }

        if (NON_STAFF_ROLES.contains(roleCode)) {
            throw new IllegalArgumentException(
                    "Use dedicated student or parent onboarding for role: " + roleCode);
        }

        SystemRole role = systemRoleRepository.findByRoleCode(roleCode)
                .orElseThrow(() ->
                        new EntityNotFoundException("Role not found: " + roleCode));

        if (!role.isActive()) {
            throw new IllegalArgumentException(
                    "Cannot assign inactive role: " + roleCode);
        }

        User actingAdmin = userRepository.findByEmail(adminEmail)
                .orElseThrow(() ->
                        new EntityNotFoundException("Authenticated admin user not found"));

        if (SUPER_ADMIN_ROLE_CODE.equals(roleCode)) {
            throw new AccessDeniedException(
                    "SUPER_ADMIN accounts must be created through the bootstrap process");
        }

        boolean isSuperAdmin = userRoleRepository
                .findByUserAndActiveTrue(actingAdmin)
                .stream()
                .anyMatch(userRole ->
                        userRole.getRole() != null
                                && userRole.getRole().isActive()
                                && SUPER_ADMIN_ROLE_CODE.equals(
                                        userRole.getRole().getRoleCode()));

        if (!isSuperAdmin) {
            throw new AccessDeniedException(
                    "Only an active Super Admin can assign staff roles");
        }

        // Admin-verified policy: mark emailVerified = true and leave password null
        // so the user completes account setup via /api/auth/set-password.
        User user = User.builder()
                .username(username)
                .email(email)
                .password(null)
                .firstName(firstName)
                .lastName(lastName)
                .role(resolveLegacyRole(roleCode))
                .active(true)
                .emailVerified(true)
                .build();

        User savedUser = userRepository.save(user);

        UserRole userRole = UserRole.builder()
                .user(savedUser)
                .role(role)
                .active(true)
                .assignedBy(actingAdmin)
                .assignedAt(LocalDateTime.now())
                .build();

        userRoleRepository.save(userRole);

        String setupToken = tokenService.generateToken();
        tokenService.createToken(savedUser, setupToken, TokenType.PASSWORD_SETUP);
        eventPublisher.publishEvent(
                new PasswordSetupEmailEvent(
                        savedUser.getEmail(),
                        setupToken
                )
        );

        return mapToResponse(savedUser, List.of(roleCode));
    }

    @Transactional(readOnly = true)
    public List<AdminUserResponseDTO> getAllUsers() {
        return userRepository.findAll()
                .stream()
                .map(user -> mapToResponse(user, loadActiveRoleCodes(user)))
                .toList();
    }

    @Transactional(readOnly = true)
    public AdminUserResponseDTO getUserById(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("User not found"));

        return mapToResponse(user, loadActiveRoleCodes(user));
    }

    public AdminUserResponseDTO updateUser(
            Long id,
            AdminUserUpdateRequestDTO request) {

        User user = userRepository.findById(id)
                .orElseThrow(() ->
                        new EntityNotFoundException("User not found"));

        String username = request.getUsername().trim();
        String firstName = request.getFirstName().trim();
        String lastName = request.getLastName().trim();

        if (userRepository.existsByUsernameAndIdNot(username, id)) {
            throw new IllegalArgumentException("Username is already taken");
        }

        user.setUsername(username);
        user.setFirstName(firstName);
        user.setLastName(lastName);

        User updated = userRepository.save(user);

        return mapToResponse(
                updated,
                loadActiveRoleCodes(updated)
        );
    }

    public AdminUserResponseDTO deactivateUser(Long id, String adminEmail) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("User not found"));

        if (!Boolean.TRUE.equals(user.getActive())) {
            throw new IllegalArgumentException("User is already inactive");
        }

        if (user.getEmail().equalsIgnoreCase(adminEmail)) {
            throw new IllegalArgumentException("You cannot deactivate your own account");
        }

        List<String> activeRoles = loadActiveRoleCodes(user);
        if (activeRoles.contains(SUPER_ADMIN_ROLE_CODE)) {
            long activeSuperAdminCount = userRoleRepository
                    .countByRoleRoleCodeAndActiveTrueAndUserActiveTrue(SUPER_ADMIN_ROLE_CODE);
            if (activeSuperAdminCount <= 1) {
                throw new IllegalArgumentException(
                        "Cannot deactivate the last active Super Admin");
            }
        }

        // Deactivate all active role assignments
        List<UserRole> activeUserRoles =
                userRoleRepository.findByUserAndActiveTrue(user);

        activeUserRoles.forEach(userRole ->
                userRole.setActive(false));

        userRoleRepository.saveAll(activeUserRoles);

        // Deactivate the user account
        user.setActive(false);

        User deactivated = userRepository.save(user);

        // Revoke all active refresh-token sessions
        refreshTokenService.revokeAllUserRefreshTokens(deactivated);

        return mapToResponse(deactivated, activeRoles);
    }

    private Role resolveLegacyRole(String roleCode) {
        return switch (roleCode) {
            case "SUPER_ADMIN",
                 "PRINCIPAL",
                 "OFFICE_ADMIN",
                 "ACCOUNTS_OFFICER",
                 "ACCOUNTS_STAFF",
                 "EXAM_OFFICER",
                 "EXAM_STAFF",
                 "DEPARTMENT_ADMIN",
                 "HOD",
                 "CLASS_COORDINATOR" -> Role.ADMIN;

            case "TEACHER" -> Role.TEACHER;

            case "STUDENT", "PARENT" ->
                    throw new IllegalArgumentException(
                            "Student and Parent accounts must use dedicated onboarding");

            default -> throw new IllegalArgumentException(
                    "Unsupported system role for staff creation: " + roleCode);
        };
    }

    private List<String> loadActiveRoleCodes(User user) {
        return userRoleRepository.findByUserAndActiveTrue(user)
                .stream()
                .map(UserRole::getRole)
                .filter(role -> role != null && role.isActive())
                .map(SystemRole::getRoleCode)
                .toList();
    }

    private AdminUserResponseDTO mapToResponse(User user, List<String> roleCodes) {
        return AdminUserResponseDTO.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .legacyRole(user.getRole())
                .roles(roleCodes)
                .active(user.getActive())
                .emailVerified(user.isEmailVerified())
                .passwordSet(user.getPassword() != null)
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .build();
    }
}
