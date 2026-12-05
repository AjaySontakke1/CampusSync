package com.campussync.service;

import com.campussync.dto.request.AdminClassTeacherAssignmentRequestDTO;
import com.campussync.dto.response.AdminClassTeacherAssignmentResponseDTO;
import com.campussync.entity.*;
import com.campussync.repository.*;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class ClassTeacherAssignmentService {

    private static final String SUPER_ADMIN = "SUPER_ADMIN";

    private final ClassTeacherAssignmentRepository assignmentRepository;
    private final TeacherRepository teacherRepository;
    private final CourseRepository courseRepository;
    private final SemesterRepository semesterRepository;
    private final AcademicYearRepository academicYearRepository;
    private final UserRepository userRepository;
    private final SystemRoleRepository systemRoleRepository;
    private final UserRoleRepository userRoleRepository;

    private void ensureSuperAdmin(String email) {

        User admin = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new EntityNotFoundException("Admin account not found"));

        if (!Boolean.TRUE.equals(admin.getActive())) {
            throw new AccessDeniedException("Admin account is inactive");
        }

        SystemRole role = systemRoleRepository.findByRoleCode(SUPER_ADMIN)
                .orElseThrow(() ->
                        new EntityNotFoundException("SUPER_ADMIN role not found"));

        if (!role.isActive()
                || !userRoleRepository.existsByUserAndRoleAndActiveTrue(admin, role)) {
            throw new AccessDeniedException(
                    "Only an active SUPER_ADMIN can manage class teacher assignments");
        }
    }

    public AdminClassTeacherAssignmentResponseDTO createAssignment(
            AdminClassTeacherAssignmentRequestDTO request,
            String adminEmail) {

        ensureSuperAdmin(adminEmail);

        Teacher teacher = findActiveTeacher(request.getTeacherId());
        Course course = findActiveCourse(request.getCourseId());
        Semester semester = findActiveSemester(request.getSemesterId(), course);
        AcademicYear academicYear =
                findActiveAcademicYear(request.getAcademicYearId());

        String division = request.getDivision().trim();

        if (assignmentRepository
                .existsByCourseAndSemesterAndAcademicYearAndDivisionAndActiveTrue(
                        course, semester, academicYear, division)) {
            throw new IllegalArgumentException(
                    "A class teacher is already assigned to this class");
        }

        ClassTeacherAssignment assignment = ClassTeacherAssignment.builder()
                .teacher(teacher)
                .course(course)
                .semester(semester)
                .academicYear(academicYear)
                .division(division)
                .active(true)
                .build();

        return mapToResponse(assignmentRepository.save(assignment));
    }

    @Transactional(readOnly = true)
    public List<AdminClassTeacherAssignmentResponseDTO> getAllAssignments() {
        return assignmentRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public AdminClassTeacherAssignmentResponseDTO getAssignmentById(Long id) {
        return mapToResponse(findAssignment(id));
    }

    public AdminClassTeacherAssignmentResponseDTO updateAssignment(
            Long id,
            AdminClassTeacherAssignmentRequestDTO request,
            String adminEmail) {

        ensureSuperAdmin(adminEmail);

        ClassTeacherAssignment assignment = findAssignment(id);

        Teacher teacher = findActiveTeacher(request.getTeacherId());
        Course course = findActiveCourse(request.getCourseId());
        Semester semester = findActiveSemester(request.getSemesterId(), course);
        AcademicYear academicYear =
                findActiveAcademicYear(request.getAcademicYearId());

        String division = request.getDivision().trim();

        assignmentRepository
                .findByCourseAndSemesterAndAcademicYearAndDivisionAndActiveTrue(
                        course, semester, academicYear, division)
                .ifPresent(existing -> {
                    if (!existing.getAssignmentId().equals(id)) {
                        throw new IllegalArgumentException(
                                "A class teacher is already assigned to this class");
                    }
                });

        assignment.setTeacher(teacher);
        assignment.setCourse(course);
        assignment.setSemester(semester);
        assignment.setAcademicYear(academicYear);
        assignment.setDivision(division);

        return mapToResponse(assignmentRepository.save(assignment));
    }

    public AdminClassTeacherAssignmentResponseDTO deactivateAssignment(
            Long id,
            String adminEmail) {

        ensureSuperAdmin(adminEmail);

        ClassTeacherAssignment assignment = findAssignment(id);

        if (!assignment.isActive()) {
            throw new IllegalArgumentException(
                    "Class teacher assignment is already inactive");
        }

        assignment.setActive(false);

        return mapToResponse(assignmentRepository.save(assignment));
    }

    private ClassTeacherAssignment findAssignment(Long id) {
        return assignmentRepository.findById(id)
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Class teacher assignment not found"));
    }

    private Teacher findActiveTeacher(Long id) {
        Teacher teacher = teacherRepository.findById(id)
                .orElseThrow(() ->
                        new EntityNotFoundException("Teacher not found"));

        if (!Boolean.TRUE.equals(teacher.getUser().getActive())) {
            throw new IllegalArgumentException("Teacher account is inactive");
        }

        return teacher;
    }

    private Course findActiveCourse(Long id) {
        Course course = courseRepository.findById(id)
                .orElseThrow(() ->
                        new EntityNotFoundException("Course not found"));

        if (!course.isActive()) {
            throw new IllegalArgumentException("Course is inactive");
        }

        return course;
    }

    private Semester findActiveSemester(Long id, Course course) {
        Semester semester = semesterRepository
                .findBySemesterIdAndCourse(id, course)
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Semester not found for selected course"));

        if (!semester.isActive()) {
            throw new IllegalArgumentException("Semester is inactive");
        }

        return semester;
    }

    private AcademicYear findActiveAcademicYear(Long id) {
        AcademicYear year = academicYearRepository.findById(id)
                .orElseThrow(() ->
                        new EntityNotFoundException("Academic year not found"));

        if (!year.isActive()) {
            throw new IllegalArgumentException("Academic year is inactive");
        }

        return year;
    }

    private AdminClassTeacherAssignmentResponseDTO mapToResponse(
            ClassTeacherAssignment assignment) {

        Teacher teacher = assignment.getTeacher();

        return AdminClassTeacherAssignmentResponseDTO.builder()
                .assignmentId(assignment.getAssignmentId())
                .teacherId(teacher.getTeacherId())
                .teacherName(
                        teacher.getUser().getFirstName() + " "
                                + teacher.getUser().getLastName())
                .employeeId(teacher.getEmployeeId())
                .courseId(assignment.getCourse().getCourseId())
                .courseName(assignment.getCourse().getCourseName())
                .semesterId(assignment.getSemester().getSemesterId())
                .semesterName(assignment.getSemester().getSemesterName())
                .academicYearId(
                        assignment.getAcademicYear().getAcademicYearId())
                .academicYearName(assignment.getAcademicYear().getName())
                .division(assignment.getDivision())
                .active(assignment.isActive())
                .assignedAt(assignment.getAssignedAt())
                .build();
    }
}
