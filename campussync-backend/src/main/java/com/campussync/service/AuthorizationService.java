package com.campussync.service;

import com.campussync.entity.Permission;
import com.campussync.entity.RolePermission;
import com.campussync.entity.SystemRole;
import com.campussync.entity.User;
import com.campussync.entity.UserRole;
import com.campussync.repository.RolePermissionRepository;
import com.campussync.repository.UserRoleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AuthorizationService {

    private final UserRoleRepository userRoleRepository;
    private final RolePermissionRepository rolePermissionRepository;

    @Transactional(readOnly = true)
    public Set<GrantedAuthority> loadAuthorities(User user) {

        Set<GrantedAuthority> authorities = new LinkedHashSet<>();

        // Find all active roles assigned to this user.
        var userRoles =
                userRoleRepository.findByUserAndActiveTrue(user);

        for (UserRole userRole : userRoles) {

            SystemRole role = userRole.getRole();

            // Ignore inactive roles.
            if (role == null || !role.isActive()) {
                continue;
            }

            // Add role authority.
            authorities.add(
                    new SimpleGrantedAuthority(
                            "ROLE_" + role.getRoleCode()
                    )
            );

            // Find permissions assigned to this role.
            var rolePermissions =
                    rolePermissionRepository.findByRole(role);

            for (RolePermission rolePermission : rolePermissions) {

                Permission permission = rolePermission.getPermission();

                // Ignore missing or inactive permissions.
                if (permission == null || !permission.isActive()) {
                    continue;
                }

                // Add permission authority.
                authorities.add(
                        new SimpleGrantedAuthority(
                                permission.getPermissionCode()
                        )
                );
            }
        }

        return authorities;
    }
}
