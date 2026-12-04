package com.campussync.repository;

import com.campussync.entity.SystemRole;
import com.campussync.entity.User;
import com.campussync.entity.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface UserRoleRepository
        extends JpaRepository<UserRole, Long> {

    List<UserRole> findByUserAndActiveTrue(User user);

    boolean existsByUserAndRoleAndActiveTrue(
            User user,
            SystemRole role
    );

    long countByRoleRoleCodeAndActiveTrueAndUserActiveTrue(String roleCode);
}
