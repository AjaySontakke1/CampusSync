package com.campussync.service;

import com.campussync.dto.request.AdminTeacherCreateRequestDTO;
import com.campussync.dto.request.AdminTeacherUpdateRequestDTO;
import com.campussync.dto.response.AdminTeacherResponseDTO;
import com.campussync.entity.Department;
import com.campussync.entity.SystemRole;
import com.campussync.entity.Teacher;
import com.campussync.entity.User;
import com.campussync.entity.UserRole;
import com.campussync.enums.Role;
import com.campussync.enums.TokenType;
import com.campussync.event.PasswordSetupEmailEvent;
import com.campussync.repository.DepartmentRepository;
import com.campussync.repository.SystemRoleRepository;
import com.campussync.repository.TeacherRepository;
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

@Service
@RequiredArgsConstructor
@Transactional
public class TeacherService {

    private static final String SUPER_ADMIN = "SUPER_ADMIN";
    private static final String TEACHER_ROLE = "TEACHER";

    private final TeacherRepository teacherRepository;
    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final SystemRoleRepository systemRoleRepository;
    private final UserRoleRepository userRoleRepository;
    private final VerificationTokenService tokenService;
    private final ApplicationEventPublisher eventPublisher;
    private final RefreshTokenService refreshTokenService;

    // CREATE TEACHER
    public AdminTeacherResponseDTO createTeacher(
            AdminTeacherCreateRequestDTO request,
            String adminEmail) {

        User actingAdmin = findUserByEmail(adminEmail);

        // Only an active Super Admin can create teacher accounts.
        ensureSuperAdmin(actingAdmin);

        String username = request.getUsername().trim();
        String email = request.getEmail().trim();
        String employeeId = request.getEmployeeId().trim();

        if (userRepository.existsByEmail(email)) {
            throw new IllegalArgumentException(
                    "Email is already registered");
        }

        if (userRepository.existsByUsername(username)) {
            throw new IllegalArgumentException(
                    "Username is already taken");
        }

        if (teacherRepository.existsByEmployeeId(employeeId)) {
            throw new IllegalArgumentException(
                    "Employee ID is already registered");
        }

        Department department = findActiveDepartment(
                request.getDepartmentId());

        SystemRole teacherRole = systemRoleRepository
                .findByRoleCode(TEACHER_ROLE)
                .orElseThrow(() -> new EntityNotFoundException(
                        "TEACHER system role not found"));

        if (!teacherRole.isActive()) {
            throw new IllegalArgumentException(
                    "TEACHER system role is inactive");
        }

        User user = User.builder()
                .username(username)
                .email(email)
                .password(null)
                .firstName(request.getFirstName().trim())
                .lastName(request.getLastName().trim())
                .role(Role.TEACHER)
                .active(true)
                .emailVerified(true)
                .build();

        User savedUser = userRepository.save(user);

        UserRole userRole = UserRole.builder()
                .user(savedUser)
                .role(teacherRole)
                .active(true)
                .assignedBy(actingAdmin)
                .assignedAt(LocalDateTime.now())
                .build();

        userRoleRepository.save(userRole);

        Teacher teacher = Teacher.builder()
                .user(savedUser)
                .employeeId(employeeId)
                .department(department)
                .designation(request.getDesignation().trim())
                .joiningDate(request.getJoiningDate())
                .phone(request.getPhone())
                .qualification(request.getQualification())
                .build();

        Teacher savedTeacher = teacherRepository.save(teacher);

        // Generate password setup token.
        String setupToken = tokenService.generateToken();

        tokenService.createToken(
                savedUser,
                setupToken,
                TokenType.PASSWORD_SETUP
        );

        // Existing listener sends the email after transaction commit.
        eventPublisher.publishEvent(
                new PasswordSetupEmailEvent(
                        savedUser.getEmail(),
                        setupToken
                )
        );

        return mapToResponse(savedTeacher);
    }

    // GET ALL TEACHERS
    @Transactional(readOnly = true)
    public List<AdminTeacherResponseDTO> getAllTeachers() {

        return teacherRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // GET TEACHER BY ID
    @Transactional(readOnly = true)
    public AdminTeacherResponseDTO getTeacherById(Long teacherId) {

        return mapToResponse(findTeacher(teacherId));
    }

    // UPDATE TEACHER
    public AdminTeacherResponseDTO updateTeacher(
            Long teacherId,
            AdminTeacherUpdateRequestDTO request) {

        Teacher teacher = findTeacher(teacherId);

        String employeeId = request.getEmployeeId().trim();

        if (teacherRepository.existsByEmployeeIdAndTeacherIdNot(
                employeeId, teacherId)) {
            throw new IllegalArgumentException(
                    "Employee ID is already registered");
        }

        Department department = findActiveDepartment(
                request.getDepartmentId());

        User user = teacher.getUser();

        user.setFirstName(request.getFirstName().trim());
        user.setLastName(request.getLastName().trim());

        teacher.setEmployeeId(employeeId);
        teacher.setDepartment(department);
        teacher.setDesignation(request.getDesignation().trim());
        teacher.setJoiningDate(request.getJoiningDate());
        teacher.setPhone(request.getPhone());
        teacher.setQualification(request.getQualification());

        userRepository.save(user);

        return mapToResponse(teacherRepository.save(teacher));
    }

    // DEACTIVATE TEACHER
    public AdminTeacherResponseDTO deactivateTeacher(Long teacherId) {

        Teacher teacher = findTeacher(teacherId);
        User user = teacher.getUser();

        if (!Boolean.TRUE.equals(user.getActive())) {
            throw new IllegalArgumentException(
                    "Teacher account is already inactive");
        }

        List<UserRole> activeRoles =
                userRoleRepository.findByUserAndActiveTrue(user);

        activeRoles.forEach(role -> role.setActive(false));

        userRoleRepository.saveAll(activeRoles);

        user.setActive(false);
        userRepository.save(user);

        refreshTokenService.revokeAllUserRefreshTokens(user);

        return mapToResponse(teacher);
    }

    // REACTIVATE TEACHER
    public AdminTeacherResponseDTO reactivateTeacher(
            Long teacherId,
            String adminEmail) {

        Teacher teacher = findTeacher(teacherId);
        User user = teacher.getUser();

        if (Boolean.TRUE.equals(user.getActive())) {
            throw new IllegalArgumentException(
                    "Teacher account is already active");
        }

        User actingAdmin = findUserByEmail(adminEmail);

        user.setActive(true);
        userRepository.save(user);

        ensureTeacherRoleAssigned(user, actingAdmin);

        return mapToResponse(teacher);
    }

    // VERIFY ACTIVE SUPER ADMIN
    private void ensureSuperAdmin(User admin) {

        boolean isSuperAdmin = userRoleRepository
                .findByUserAndActiveTrue(admin)
                .stream()
                .anyMatch(userRole ->
                        userRole.getRole() != null
                                && userRole.getRole().isActive()
                                && SUPER_ADMIN.equals(
                                        userRole.getRole().getRoleCode()));

        if (!isSuperAdmin) {
            throw new AccessDeniedException(
                    "Only an active Super Admin can create teacher accounts");
        }
    }

    // FIND USER
    private User findUserByEmail(String email) {

        return userRepository.findByEmail(email)
                .orElseThrow(() -> new EntityNotFoundException(
                        "User not found: " + email));
    }

    // FIND TEACHER
    private Teacher findTeacher(Long teacherId) {

        return teacherRepository.findById(teacherId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Teacher not found with ID: " + teacherId));
    }

    // FIND ACTIVE DEPARTMENT
    private Department findActiveDepartment(Long departmentId) {

        Department department = departmentRepository.findById(departmentId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Department not found: " + departmentId));

        if (!Boolean.TRUE.equals(department.getActive())) {
            throw new IllegalArgumentException(
                    "Cannot assign teacher to an inactive department");
        }

        return department;
    }

    // ASSIGN OR RESTORE TEACHER ROLE
    private void ensureTeacherRoleAssigned(
            User teacherUser,
            User actingAdmin) {

        SystemRole teacherRole = systemRoleRepository
                .findByRoleCode(TEACHER_ROLE)
                .orElseThrow(() -> new EntityNotFoundException(
                        "TEACHER system role not found"));

        if (!teacherRole.isActive()) {
            throw new IllegalArgumentException(
                    "TEACHER system role is inactive");
        }

        UserRole existing = userRoleRepository
                .findByUserAndRole(teacherUser, teacherRole)
                .orElse(null);

        if (existing != null) {

            if (!existing.isActive()) {
                existing.setActive(true);
                existing.setAssignedBy(actingAdmin);
                existing.setAssignedAt(LocalDateTime.now());

                userRoleRepository.save(existing);
            }

            return;
        }

        UserRole assignment = UserRole.builder()
                .user(teacherUser)
                .role(teacherRole)
                .active(true)
                .assignedBy(actingAdmin)
                .assignedAt(LocalDateTime.now())
                .build();

        userRoleRepository.save(assignment);
    }

    // MAP ENTITY TO RESPONSE DTO
    private AdminTeacherResponseDTO mapToResponse(Teacher teacher) {

        User user = teacher.getUser();
        Department department = teacher.getDepartment();

        return AdminTeacherResponseDTO.builder()
                .teacherId(teacher.getTeacherId())
                .userId(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .employeeId(teacher.getEmployeeId())
                .departmentId(department.getDepartmentId())
                .departmentName(department.getDepartmentName())
                .departmentCode(department.getDepartmentCode())
                .designation(teacher.getDesignation())
                .joiningDate(teacher.getJoiningDate())
                .phone(teacher.getPhone())
                .qualification(teacher.getQualification())
                .active(Boolean.TRUE.equals(user.getActive()))
                .emailVerified(user.isEmailVerified())
                .passwordSet(user.getPassword() != null)
                .build();
    }
}
