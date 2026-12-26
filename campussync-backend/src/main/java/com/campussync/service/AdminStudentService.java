package com.campussync.service;

import com.campussync.dto.request.AdminStudentCreateRequestDTO;
import com.campussync.dto.request.AdminStudentUpdateRequestDTO;
import com.campussync.dto.response.AdminStudentResponseDTO;
import com.campussync.entity.AdmissionCategory;
import com.campussync.entity.Course;
import com.campussync.entity.Parent;
import com.campussync.entity.Semester;
import com.campussync.entity.Student;
import com.campussync.entity.SystemRole;
import com.campussync.entity.User;
import com.campussync.entity.UserRole;
import com.campussync.enums.Role;
import com.campussync.enums.TokenType;
import com.campussync.event.PasswordSetupEmailEvent;
import com.campussync.repository.AdmissionCategoryRepository;
import com.campussync.repository.CourseRepository;
import com.campussync.repository.ParentRepository;
import com.campussync.repository.SemesterRepository;
import com.campussync.repository.StudentRepository;
import com.campussync.repository.SystemRoleRepository;
import com.campussync.repository.UserRepository;
import com.campussync.repository.UserRoleRepository;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class AdminStudentService {

    private static final String STUDENT_ROLE_CODE = "STUDENT";

    private final StudentRepository studentRepository;
    private final UserRepository userRepository;
    private final CourseRepository courseRepository;
    private final SemesterRepository semesterRepository;
    private final ParentRepository parentRepository;
    private final AdmissionCategoryRepository admissionCategoryRepository;
    private final SystemRoleRepository systemRoleRepository;
    private final UserRoleRepository userRoleRepository;
    private final VerificationTokenService tokenService;
    private final ApplicationEventPublisher eventPublisher;
    private final RefreshTokenService refreshTokenService;

    public AdminStudentResponseDTO createStudent(
            AdminStudentCreateRequestDTO request,
            String adminEmail) {

        String username = request.getUsername().trim();
        String email = request.getEmail().trim();
        String firstName = request.getFirstName().trim();
        String lastName = request.getLastName().trim();
        String rollNumber = request.getRollNumber().trim();
        String registrationNumber = request.getRegistrationNumber().trim();

        if (userRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("Email is already registered");
        }
        if (userRepository.existsByUsername(username)) {
            throw new IllegalArgumentException("Username is already taken");
        }
        if (studentRepository.existsByRollNumber(rollNumber)) {
            throw new IllegalArgumentException("Roll number is already assigned");
        }
        if (studentRepository.existsByRegistrationNumber(registrationNumber)) {
            throw new IllegalArgumentException("Registration number is already assigned");
        }

        Course course = resolveActiveCourse(request.getCourseId());
        Semester semester = resolveActiveSemesterForCourse(request.getSemesterId(), course);
        Parent parent = resolveActiveParentIfProvided(request.getParentId());
        AdmissionCategory category =
                resolveActiveAdmissionCategoryIfProvided(request.getAdmissionCategoryId());

        User actingAdmin = userRepository.findByEmail(adminEmail).orElse(null);

        User user = User.builder()
                .username(username)
                .email(email)
                .password(null)
                .firstName(firstName)
                .lastName(lastName)
                .role(Role.STUDENT)
                .active(true)
                .emailVerified(true)
                .build();

        User savedUser = userRepository.save(user);
        ensureStudentRoleAssigned(savedUser, actingAdmin);

        Student student = Student.builder()
                .user(savedUser)
                .rollNumber(rollNumber)
                .registrationNumber(registrationNumber)
                .course(course)
                .semester(semester)
                .division(cleanOptional(request.getDivision()))
                .admissionYear(request.getAdmissionYear())
                .dateOfBirth(request.getDateOfBirth())
                .phone(cleanOptional(request.getPhone()))
                .address(cleanOptional(request.getAddress()))
                .admissionCategory(category)
                .parent(parent)
                .build();

        Student savedStudent = studentRepository.save(student);

        String setupToken = tokenService.generateToken();
        tokenService.createToken(savedUser, setupToken, TokenType.PASSWORD_SETUP);
        eventPublisher.publishEvent(new PasswordSetupEmailEvent(savedUser.getEmail(), setupToken));

        return toResponse(savedStudent);
    }

    @Transactional(readOnly = true)
    public List<AdminStudentResponseDTO> getAllStudents() {
        return studentRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public AdminStudentResponseDTO getStudentById(Long studentId) {
        return toResponse(findStudent(studentId));
    }

    public AdminStudentResponseDTO updateStudent(
            Long studentId,
            AdminStudentUpdateRequestDTO request) {

        Student student = findStudent(studentId);
        User user = student.getUser();

        String username = request.getUsername().trim();
        String rollNumber = request.getRollNumber().trim();
        String registrationNumber = request.getRegistrationNumber().trim();

        if (userRepository.existsByUsernameAndIdNot(username, user.getId())) {
            throw new IllegalArgumentException("Username is already taken");
        }
        if (studentRepository.existsByRollNumberAndStudentIdNot(rollNumber, studentId)) {
            throw new IllegalArgumentException("Roll number is already assigned to another student");
        }
        if (studentRepository.existsByRegistrationNumberAndStudentIdNot(registrationNumber, studentId)) {
            throw new IllegalArgumentException("Registration number is already assigned to another student");
        }

        Course course = resolveActiveCourse(request.getCourseId());
        Semester semester = resolveActiveSemesterForCourse(request.getSemesterId(), course);
        Parent parent = resolveActiveParentIfProvided(request.getParentId());
        AdmissionCategory category =
                resolveActiveAdmissionCategoryIfProvided(request.getAdmissionCategoryId());

        user.setUsername(username);
        user.setFirstName(request.getFirstName().trim());
        user.setLastName(request.getLastName().trim());
        userRepository.save(user);

        student.setRollNumber(rollNumber);
        student.setRegistrationNumber(registrationNumber);
        student.setCourse(course);
        student.setSemester(semester);
        student.setDivision(cleanOptional(request.getDivision()));
        student.setAdmissionYear(request.getAdmissionYear());
        student.setDateOfBirth(request.getDateOfBirth());
        student.setPhone(cleanOptional(request.getPhone()));
        student.setAddress(cleanOptional(request.getAddress()));
        if (category != null) {
            student.setAdmissionCategory(category);
        }
        if (parent != null) {
            student.setParent(parent);
        }

        return toResponse(studentRepository.save(student));
    }

    public AdminStudentResponseDTO deactivateStudent(Long studentId) {
        Student student = findStudent(studentId);
        User user = student.getUser();

        if (!Boolean.TRUE.equals(user.getActive())) {
            throw new IllegalArgumentException("Student account is already inactive");
        }

        List<UserRole> activeRoles = userRoleRepository.findByUserAndActiveTrue(user);
        activeRoles.forEach(userRole -> userRole.setActive(false));
        userRoleRepository.saveAll(activeRoles);

        user.setActive(false);
        userRepository.save(user);
        refreshTokenService.revokeAllUserRefreshTokens(user);

        return toResponse(student);
    }

    public AdminStudentResponseDTO reactivateStudent(Long studentId, String adminEmail) {
        Student student = findStudent(studentId);
        User user = student.getUser();

        if (Boolean.TRUE.equals(user.getActive())) {
            throw new IllegalArgumentException("Student account is already active");
        }

        user.setActive(true);
        userRepository.save(user);

        User actingAdmin = userRepository.findByEmail(adminEmail).orElse(null);
        ensureStudentRoleAssigned(user, actingAdmin);

        return toResponse(student);
    }

    private Student findStudent(Long studentId) {
        return studentRepository.findById(studentId)
                .orElseThrow(() -> new EntityNotFoundException("Student not found: " + studentId));
    }

    private Course resolveActiveCourse(Long courseId) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new EntityNotFoundException("Course not found: " + courseId));
        if (!course.isActive()) {
            throw new IllegalArgumentException("Course is inactive: " + course.getCourseCode());
        }
        return course;
    }

    private Semester resolveActiveSemesterForCourse(Long semesterId, Course course) {
        Semester semester = semesterRepository.findById(semesterId)
                .orElseThrow(() -> new EntityNotFoundException("Semester not found: " + semesterId));
        if (!semester.isActive()) {
            throw new IllegalArgumentException("Semester is inactive: " + semester.getSemesterName());
        }
        if (semester.getCourse() == null || !semester.getCourse().getCourseId().equals(course.getCourseId())) {
            throw new IllegalArgumentException("Selected semester does not belong to the specified course");
        }
        return semester;
    }

    private Parent resolveActiveParentIfProvided(Long parentId) {
        if (parentId == null) {
            return null;
        }
        Parent parent = parentRepository.findById(parentId)
                .orElseThrow(() -> new EntityNotFoundException("Parent not found: " + parentId));
        if (parent.getUser() == null || !Boolean.TRUE.equals(parent.getUser().getActive())) {
            throw new IllegalArgumentException("Cannot link an inactive parent account");
        }
        return parent;
    }

    private AdmissionCategory resolveActiveAdmissionCategoryIfProvided(Long categoryId) {
        if (categoryId == null) {
            return null;
        }
        AdmissionCategory category = admissionCategoryRepository.findById(categoryId)
                .orElseThrow(() ->
                        new EntityNotFoundException("Admission category not found: " + categoryId));
        if (!category.isActive()) {
            throw new IllegalArgumentException(
                    "Admission category is inactive: " + category.getCategoryCode());
        }
        return category;
    }

    private void ensureStudentRoleAssigned(User studentUser, User actingAdmin) {
        SystemRole studentRole = systemRoleRepository.findByRoleCode(STUDENT_ROLE_CODE).orElse(null);
        if (studentRole == null || !studentRole.isActive()) {
            return;
        }

        UserRole existing = userRoleRepository.findByUserAndRole(studentUser, studentRole).orElse(null);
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
                .user(studentUser)
                .role(studentRole)
                .active(true)
                .assignedBy(actingAdmin)
                .assignedAt(LocalDateTime.now())
                .build();
        userRoleRepository.save(assignment);
    }

    private String cleanOptional(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private AdminStudentResponseDTO toResponse(Student student) {
        User user = student.getUser();
        Course course = student.getCourse();
        Semester semester = student.getSemester();
        AdmissionCategory category = student.getAdmissionCategory();
        Parent parent = student.getParent();

        String parentName = parent != null
                ? (parent.getFirstName() + " " + parent.getLastName()).trim()
                : null;

        return AdminStudentResponseDTO.builder()
                .studentId(student.getStudentId())
                .userId(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .rollNumber(student.getRollNumber())
                .registrationNumber(student.getRegistrationNumber())
                .courseId(course.getCourseId())
                .courseCode(course.getCourseCode())
                .courseName(course.getCourseName())
                .semesterId(semester.getSemesterId())
                .semesterName(semester.getSemesterName())
                .admissionCategoryId(
                        category != null ? category.getCategoryId() : null
                )
                .admissionCategoryName(
                        category != null ? category.getCategoryName() : null
                )
                .division(student.getDivision())
                .admissionYear(student.getAdmissionYear())
                .dateOfBirth(student.getDateOfBirth())
                .phone(student.getPhone())
                .address(student.getAddress())
                .parentId(parent != null ? parent.getParentId() : null)
                .parentName(parentName)
                .active(Boolean.TRUE.equals(user.getActive()))
                .emailVerified(user.isEmailVerified())
                .passwordSet(user.getPassword() != null && !user.getPassword().isBlank())
                .build();
    }
}
