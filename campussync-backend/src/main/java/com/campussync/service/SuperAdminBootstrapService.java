package com.campussync.service;

import com.campussync.entity.SystemRole;
import com.campussync.entity.User;
import com.campussync.entity.UserRole;
import com.campussync.enums.Role;
import com.campussync.repository.SystemRoleRepository;
import com.campussync.repository.UserRepository;
import com.campussync.repository.UserRoleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class SuperAdminBootstrapService {

    private static final String SUPER_ADMIN_ROLE_CODE = "SUPER_ADMIN";

    private final UserRepository userRepository;
    private final SystemRoleRepository systemRoleRepository;
    private final UserRoleRepository userRoleRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${campussync.bootstrap.super-admin.enabled:false}")
    private boolean bootstrapEnabled;

    @Value("${campussync.bootstrap.super-admin.username:superadmin}")
    private String username;

    @Value("${campussync.bootstrap.super-admin.email:}")
    private String email;

    @Value("${campussync.bootstrap.super-admin.password:}")
    private String rawPassword;

    @Value("${campussync.bootstrap.super-admin.first-name:Super}")
    private String firstName;

    @Value("${campussync.bootstrap.super-admin.last-name:Admin}")
    private String lastName;

    @Transactional
    public void bootstrapSuperAdmin() {
        if (!bootstrapEnabled) {
            log.info("Super Admin bootstrap is disabled. Skipping initial Super Admin creation.");
            return;
        }

        if (isBlank(email) || isBlank(rawPassword)) {
            log.warn("Super Admin bootstrap is enabled, but SUPER_ADMIN_EMAIL or SUPER_ADMIN_PASSWORD is missing. Skipping creation.");
            return;
        }

        String normalizedEmail = email.trim();
        String normalizedUsername = isBlank(username) ? normalizedEmail : username.trim();
        String normalizedFirstName = isBlank(firstName) ? "Super" : firstName.trim();
        String normalizedLastName = isBlank(lastName) ? "Admin" : lastName.trim();

        SystemRole superAdminRole = systemRoleRepository.findByRoleCode(SUPER_ADMIN_ROLE_CODE)
                .orElseThrow(() -> new IllegalStateException(
                        "Required system role '" + SUPER_ADMIN_ROLE_CODE + "' was not seeded."));

        Optional<User> existingUserOpt = userRepository.findByEmail(normalizedEmail);
        if (existingUserOpt.isPresent()) {
            User existingUser = existingUserOpt.get();
            boolean alreadySuperAdmin = userRoleRepository.existsByUserAndRoleAndActiveTrue(
                    existingUser, superAdminRole);

            if (alreadySuperAdmin) {
                log.info("Initial Super Admin account '{}' already exists with SUPER_ADMIN role. Skipping.",
                        normalizedEmail);
            } else {
                log.warn("Super Admin bootstrap aborted: an account with email '{}' already exists without SUPER_ADMIN role. Refusing to auto-promote existing account.",
                        normalizedEmail);
            }
            return;
        }

        if (userRepository.existsByUsername(normalizedUsername)) {
            log.warn("Super Admin bootstrap aborted: username '{}' is already taken by another account.",
                    normalizedUsername);
            return;
        }

        User superAdminUser = User.builder()
                .username(normalizedUsername)
                .email(normalizedEmail)
                .password(passwordEncoder.encode(rawPassword))
                .firstName(normalizedFirstName)
                .lastName(normalizedLastName)
                .role(Role.ADMIN)
                .active(true)
                .emailVerified(true)
                .build();

        User savedUser = userRepository.save(superAdminUser);

        UserRole userRole = UserRole.builder()
                .user(savedUser)
                .role(superAdminRole)
                .active(true)
                .assignedBy(null)
                .assignedAt(LocalDateTime.now())
                .build();

        userRoleRepository.save(userRole);

        log.info("Initial Super Admin account '{}' created and assigned {} role.",
                normalizedEmail, SUPER_ADMIN_ROLE_CODE);
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
