package com.campussync.repository;

import com.campussync.entity.Permission;
import com.campussync.entity.RolePermission;
import com.campussync.entity.SystemRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RolePermissionRepository
        extends JpaRepository<RolePermission, Long> {

    List<RolePermission> findByRole(SystemRole role);

    boolean existsByRoleAndPermission(
            SystemRole role,
            Permission permission
    );
}
