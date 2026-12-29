package com.campussync.service;

import com.campussync.entity.Permission;
import com.campussync.entity.RolePermission;
import com.campussync.entity.SystemRole;
import com.campussync.repository.PermissionRepository;
import com.campussync.repository.RolePermissionRepository;
import com.campussync.repository.SystemRoleRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthorizationSeedService {

    private static final Set<String> PREDEFINED_ROLE_CODES = Set.of(
            "SUPER_ADMIN",
            "PRINCIPAL",
            "OFFICE_ADMIN",
            "ACCOUNTS_OFFICER",
            "ACCOUNTS_STAFF",
            "EXAM_OFFICER",
            "EXAM_STAFF",
            "DEPARTMENT_ADMIN",
            "HOD",
            "CLASS_COORDINATOR",
            "TEACHER",
            "STUDENT",
            "PARENT"
    );

    public static boolean isPredefinedRole(String roleCode) {
        return roleCode != null && PREDEFINED_ROLE_CODES.contains(roleCode.trim().toUpperCase());
    }

    private final SystemRoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final RolePermissionRepository rolePermissionRepository;

    private record PermissionDefinition(
            String code,
            String name,
            String module,
            String description
    ) {}

    private record RoleDefinition(
            String code,
            String name,
            String description
    ) {}

    @Transactional
    public void seedAuthorizationData() {

        // Step 1: Create missing permissions
        Map<String, Permission> permissions = seedPermissions();

        // Step 2: Create missing predefined roles
        seedRoles();

        // Step 3: Synchronize default permissions for predefined roles
        // (additive only: preserves custom roles and manually assigned permissions)
        seedRolePermissions(permissions);
    }

    private Map<String, Permission> seedPermissions() {

        Map<String, Permission> permissions = new HashMap<>();

        for (PermissionDefinition definition : permissionDefinitions()) {

            Permission permission = permissionRepository
                    .findByPermissionCode(definition.code())
                    .orElseGet(() -> permissionRepository.save(
                            Permission.builder()
                                    .permissionCode(definition.code())
                                    .permissionName(definition.name())
                                    .module(definition.module())
                                    .description(definition.description())
                                    .active(true)
                                    .build()
                    ));

            permissions.put(definition.code(), permission);
        }

        return permissions;
    }

    private void seedRoles() {

        for (RoleDefinition definition : roleDefinitions()) {

            SystemRole existing = roleRepository.findByRoleCode(definition.code()).orElse(null);
            if (existing != null) {
                if (!existing.isSystemRole()) {
                    existing.setSystemRole(true);
                    roleRepository.save(existing);
                }
                continue;
            }

            SystemRole role = SystemRole.builder()
                    .roleCode(definition.code())
                    .roleName(definition.name())
                    .description(definition.description())
                    .active(true)
                    .systemRole(true)
                    .build();

            roleRepository.save(role);
        }
    }

    private void seedRolePermissions(
            Map<String, Permission> permissions) {

        // Super Admin always receives all developer-defined permissions.
        syncRolePermissions(
                "SUPER_ADMIN",
                new ArrayList<>(permissions.keySet()),
                permissions
        );

        // Process only predefined roles listed in our default mapping.
        // Custom roles are not included in this map.
        Map<String, List<String>> defaultMappings =
                defaultRolePermissions();

        for (Map.Entry<String, List<String>> entry
                : defaultMappings.entrySet()) {

            String roleCode = entry.getKey();
            List<String> permissionCodes = "SUPER_ADMIN".equals(roleCode)
                    ? new ArrayList<>(permissions.keySet())
                    : entry.getValue();

            syncRolePermissions(roleCode, permissionCodes, permissions);
        }
    }

    private void syncRolePermissions(
            String roleCode,
            List<String> permissionCodes,
            Map<String, Permission> permissions) {

        SystemRole role = roleRepository
                .findByRoleCode(roleCode)
                .orElse(null);

        if (role == null) {
            log.warn(
                    "Default role {} was not found. Skipping permission seeding.",
                    roleCode);
            return;
        }

        for (String permissionCode : permissionCodes) {

            Permission permission = permissions.get(permissionCode);

            if (permission == null) {
                log.warn(
                        "Permission {} was not found. Skipping mapping for role {}.",
                        permissionCode,
                        roleCode);
                continue;
            }

            boolean mappingExists = rolePermissionRepository
                    .existsByRoleAndPermission(role, permission);

            if (!mappingExists) {

                RolePermission rolePermission =
                        RolePermission.builder()
                                .role(role)
                                .permission(permission)
                                .build();

                rolePermissionRepository.save(rolePermission);

                log.info(
                        "Assigned permission {} to role {}",
                        permissionCode,
                        roleCode);
            }
        }
    }

    private List<RoleDefinition> roleDefinitions() {

        return List.of(
                new RoleDefinition("SUPER_ADMIN",
                        "Super Administrator",
                        "Controls the complete CampusSync system"),

                new RoleDefinition("PRINCIPAL",
                        "Principal",
                        "College-wide supervision and approvals"),

                new RoleDefinition("OFFICE_ADMIN",
                        "Office Administrator",
                        "General college office operations"),

                new RoleDefinition("ACCOUNTS_OFFICER",
                        "Accounts Officer",
                        "Manages college fees and financial operations"),

                new RoleDefinition("ACCOUNTS_STAFF",
                        "Accounts Staff",
                        "Handles routine accounts operations"),

                new RoleDefinition("EXAM_OFFICER",
                        "Examination Officer",
                        "Manages examination operations"),

                new RoleDefinition("EXAM_STAFF",
                        "Examination Staff",
                        "Handles examination processing"),

                new RoleDefinition("DEPARTMENT_ADMIN",
                        "Department Administrator",
                        "Manages department-level operations"),

                new RoleDefinition("HOD",
                        "Head of Department",
                        "Manages department academic activities"),

                new RoleDefinition("CLASS_COORDINATOR",
                        "Class Coordinator",
                        "Coordinates class-level activities"),

                new RoleDefinition("TEACHER",
                        "Teacher",
                        "Handles teaching and academic activities"),

                new RoleDefinition("STUDENT",
                        "Student",
                        "Accesses own academic information"),

                new RoleDefinition("PARENT",
                        "Parent",
                        "Accesses linked children's information")
        );
    }

    private List<PermissionDefinition> permissionDefinitions() {

        return List.of(
                // User management
                new PermissionDefinition("USER_CREATE", "Create User",
                        "USER", "Create staff user accounts"),
                new PermissionDefinition("USER_VIEW", "View Users",
                        "USER", "View user records"),
                new PermissionDefinition("USER_UPDATE", "Update User",
                        "USER", "Update user information"),
                new PermissionDefinition("USER_DEACTIVATE", "Deactivate User",
                        "USER", "Deactivate user accounts"),

                // Role and permission management
                new PermissionDefinition("ROLE_CREATE", "Create Role",
                        "AUTHORIZATION", "Create custom roles"),
                new PermissionDefinition("ROLE_VIEW", "View Roles",
                        "AUTHORIZATION", "View available roles"),
                new PermissionDefinition("ROLE_UPDATE", "Update Role",
                        "AUTHORIZATION", "Update role details"),
                new PermissionDefinition("ROLE_ASSIGN", "Assign Role",
                        "AUTHORIZATION", "Assign roles to users"),
                new PermissionDefinition("PERMISSION_ASSIGN",
                        "Assign Permission", "AUTHORIZATION",
                        "Assign permissions to roles"),

                // Student management
                new PermissionDefinition("STUDENT_CREATE", "Create Student",
                        "STUDENT", "Create student records"),
                new PermissionDefinition("STUDENT_VIEW", "View Students",
                        "STUDENT", "View student records"),
                new PermissionDefinition("STUDENT_UPDATE", "Update Student",
                        "STUDENT", "Update student records"),
                new PermissionDefinition("ADMISSION_CATEGORY_MANAGE",
                        "Manage Admission Categories", "STUDENT",
                        "Create, view, update and deactivate admission categories"),

                // Teacher management
                new PermissionDefinition("TEACHER_CREATE", "Create Teacher",
                        "TEACHER", "Create teacher records"),
                new PermissionDefinition("TEACHER_VIEW", "View Teachers",
                        "TEACHER", "View teacher records"),
                new PermissionDefinition("TEACHER_UPDATE", "Update Teacher",
                        "TEACHER", "Update teacher records"),

                // Department and course
                new PermissionDefinition("DEPARTMENT_CREATE",
                        "Create Department", "DEPARTMENT",
                        "Create departments"),
                new PermissionDefinition("DEPARTMENT_VIEW",
                        "View Departments", "DEPARTMENT",
                        "View departments"),
                new PermissionDefinition("DEPARTMENT_UPDATE",
                        "Update Department", "DEPARTMENT",
                        "Update departments"),
                new PermissionDefinition("COURSE_CREATE", "Create Course",
                        "COURSE", "Create courses"),
                new PermissionDefinition("COURSE_VIEW", "View Courses",
                        "COURSE", "View courses"),
                new PermissionDefinition("COURSE_UPDATE", "Update Course",
                        "COURSE", "Update courses"),

                // Attendance
                new PermissionDefinition("ATTENDANCE_MARK", "Mark Attendance",
                        "ATTENDANCE", "Mark student attendance"),
                new PermissionDefinition("ATTENDANCE_VIEW", "View Attendance",
                        "ATTENDANCE", "View attendance records"),

                // Accounts and fees
                new PermissionDefinition("FEE_STRUCTURE_CREATE",
                        "Create Fee Structure", "ACCOUNTS",
                        "Create fee structures"),
                new PermissionDefinition("FEE_STRUCTURE_UPDATE",
                        "Update Fee Structure", "ACCOUNTS",
                        "Update fee structures"),
                new PermissionDefinition("FEE_STRUCTURE_VIEW",
                        "View Fee Structure", "ACCOUNTS",
                        "View fee structures"),
                new PermissionDefinition("FEE_VIEW", "View Fee Records",
                        "ACCOUNTS", "View student fee records"),
                new PermissionDefinition("PAYMENT_VIEW", "View Payments",
                        "ACCOUNTS", "View payment transactions"),
                new PermissionDefinition("FEE_CONCESSION_APPROVE",
                        "Approve Fee Concession", "ACCOUNTS",
                        "Approve fee concessions"),
                new PermissionDefinition("FEE_REPORT_VIEW", "View Fee Reports",
                        "ACCOUNTS", "View financial reports"),
                new PermissionDefinition("FEE_CONCESSION_RULE_VIEW",
                        "View Fee Concession Rules", "ACCOUNTS",
                        "View configured admission category fee concession rules"),
                new PermissionDefinition("FEE_CONCESSION_RULE_MANAGE",
                        "Manage Fee Concession Rules", "ACCOUNTS",
                        "Create, update, and deactivate admission category fee concession rules"),

                // Examination
                new PermissionDefinition("EXAM_SESSION_MANAGE",
                        "Manage Exam Sessions", "EXAMINATION",
                        "Create and manage examination sessions"),
                new PermissionDefinition("EXAM_FORM_VIEW",
                        "View Exam Forms", "EXAMINATION",
                        "View examination forms"),
                new PermissionDefinition("EXAM_FORM_REVIEW",
                        "Review Exam Forms", "EXAMINATION",
                        "Approve or reject examination forms"),
                new PermissionDefinition("EXAM_SUBJECT_CORRECT",
                        "Correct Examination Subjects", "EXAMINATION",
                        "Add, remove and change examination form subjects"),
                new PermissionDefinition("EXAM_SUBJECT_HISTORY_VIEW",
                        "View Examination Subject Correction History", "EXAMINATION",
                        "View examination form subject correction history"),
                new PermissionDefinition("EXAM_RESULT_REVIEW_VIEW",
                        "View Submitted Exam Results", "EXAMINATION",
                        "View submitted examination results awaiting review"),
                new PermissionDefinition("EXAM_RESULT_REVIEW_APPROVE",
                        "Approve Submitted Exam Results", "EXAMINATION",
                        "Approve teacher-submitted examination results"),
                new PermissionDefinition("EXAM_RESULT_REVIEW_REJECT",
                        "Reject Submitted Exam Results", "EXAMINATION",
                        "Reject teacher-submitted examination results for correction"),
                new PermissionDefinition("EXAM_RESULT_PUBLISH_VIEW",
                        "View Approved Exam Results", "EXAMINATION",
                        "View approved examination results awaiting publication"),
                new PermissionDefinition("EXAM_RESULT_PUBLISH",
                        "Publish Exam Results", "EXAMINATION",
                        "Publish approved examination results to students and parents"),

                // Notices
                new PermissionDefinition("NOTICE_CREATE", "Create Notice",
                        "NOTICE", "Create college notices"),
                new PermissionDefinition("NOTICE_PUBLISH", "Publish Notice",
                        "NOTICE", "Publish college notices"),
                new PermissionDefinition("NOTICE_VIEW", "View Notices",
                        "NOTICE", "View notices"),

                // Teaching
                new PermissionDefinition("ASSIGNMENT_CREATE",
                        "Create Assignment", "ACADEMIC",
                        "Create student assignments"),
                new PermissionDefinition("ASSIGNMENT_VIEW",
                        "View Assignments", "ACADEMIC",
                        "View assignments"),
                new PermissionDefinition("ASSIGNMENT_UPDATE",
                        "Update Assignment", "ACADEMIC",
                        "Update or deactivate own assignments"),
                new PermissionDefinition("TEACHER_SUBMISSION_VIEW",
                        "View Assignment Submissions", "TEACHER_SUBMISSION",
                        "View student submissions for own assignments"),
                new PermissionDefinition("TEACHER_SUBMISSION_GRADE",
                        "Grade Assignment Submissions", "TEACHER_SUBMISSION",
                        "Grade student submissions and provide feedback"),
                new PermissionDefinition("TEACHER_LEAVE_VIEW",
                        "View Student Leave Requests", "ACADEMIC",
                        "View assigned students' leave requests"),
                new PermissionDefinition("TEACHER_LEAVE_DECIDE",
                        "Decide Student Leave Requests", "ACADEMIC",
                        "Approve or reject student leave requests"),
                new PermissionDefinition("LECTURE_NOTE_CREATE",
                        "Create Lecture Notes", "ACADEMIC",
                        "Upload lecture notes"),
                new PermissionDefinition("LECTURE_NOTE_VIEW",
                        "View Lecture Notes", "ACADEMIC",
                        "View lecture notes"),

                // Student self-service
                new PermissionDefinition("STUDENT_PROFILE_VIEW_OWN",
                        "View Own Profile", "STUDENT",
                        "View own student profile"),
                new PermissionDefinition("ATTENDANCE_VIEW_OWN",
                        "View Own Attendance", "STUDENT",
                        "View own attendance"),
                new PermissionDefinition("FEE_VIEW_OWN",
                        "View Own Fees", "STUDENT",
                        "View own fee records"),
                new PermissionDefinition("ASSIGNMENT_VIEW_OWN",
                        "View Own Assignments", "STUDENT",
                        "View assigned work"),
                new PermissionDefinition("ASSIGNMENT_SUBMIT_OWN",
                        "Submit Own Assignment", "STUDENT",
                        "Submit own assignment work"),
                new PermissionDefinition("EXAM_FORM_SUBMIT",
                        "Submit Exam Form", "STUDENT",
                        "Submit own examination form"),
                new PermissionDefinition("PAYMENT_INITIATE",
                        "Initiate Online Payment", "ACCOUNTS",
                        "Initiate an online fee payment"),

                // Parent self-service
                new PermissionDefinition("CHILD_PROFILE_VIEW",
                        "View Child Profile", "PARENT",
                        "View linked child's profile"),
                new PermissionDefinition("CHILD_ATTENDANCE_VIEW",
                        "View Child Attendance", "PARENT",
                        "View linked child's attendance"),
                new PermissionDefinition("CHILD_FEE_VIEW",
                        "View Child Fees", "PARENT",
                        "View linked child's fee records"),
                new PermissionDefinition("CHILD_NOTICE_VIEW",
                        "View Child Notices", "PARENT",
                        "View notices for linked child"),
                new PermissionDefinition("CHILD_PAYMENT_INITIATE",
                        "Initiate Child Fee Payment", "ACCOUNTS",
                        "Initiate online payment for linked child"),

                // Department and Course Status Management
                new PermissionDefinition("DEPARTMENT_STATUS_MANAGE",
                        "Manage Department Status", "DEPARTMENT",
                        "Deactivate and reactivate departments"),
                new PermissionDefinition("COURSE_STATUS_MANAGE",
                        "Manage Course Status", "COURSE",
                        "Deactivate and reactivate courses"),

                // Semester Offering Management
                new PermissionDefinition("SEMESTER_OFFERING_VIEW",
                        "View Semester Offerings", "ACADEMIC",
                        "View semester offerings"),
                new PermissionDefinition("SEMESTER_OFFERING_CREATE",
                        "Create Semester Offering", "ACADEMIC",
                        "Create semester offerings"),
                new PermissionDefinition("SEMESTER_OFFERING_UPDATE",
                        "Update Semester Offering", "ACADEMIC",
                        "Update semester offerings"),
                new PermissionDefinition("SEMESTER_OFFERING_MANAGE",
                        "Manage Semester Offering", "ACADEMIC",
                        "Manage semester offering lifecycle"),

                // Semester Subject Management
                new PermissionDefinition("SEMESTER_SUBJECT_VIEW",
                        "View Semester Subjects", "ACADEMIC",
                        "View assigned semester subjects"),
                new PermissionDefinition("SEMESTER_SUBJECT_ASSIGN",
                        "Assign Semester Subject", "ACADEMIC",
                        "Assign subjects to semester offerings"),
                new PermissionDefinition("SEMESTER_SUBJECT_DEACTIVATE",
                        "Deactivate Semester Subject", "ACADEMIC",
                        "Deactivate semester subject assignments"),

                // Teacher Subject Assignment
                new PermissionDefinition("TEACHER_ASSIGNMENT_VIEW",
                        "View Teacher Assignments", "ACADEMIC",
                        "View teacher subject assignments"),
                new PermissionDefinition("TEACHER_ASSIGNMENT_CREATE",
                        "Create Teacher Assignment", "ACADEMIC",
                        "Assign teachers to subjects"),
                new PermissionDefinition("TEACHER_ASSIGNMENT_UPDATE",
                        "Update Teacher Assignment", "ACADEMIC",
                        "Update teacher subject assignments"),
                new PermissionDefinition("TEACHER_ASSIGNMENT_DEACTIVATE",
                        "Deactivate Teacher Assignment", "ACADEMIC",
                        "Deactivate teacher subject assignments"),
                new PermissionDefinition("TEACHER_MY_ASSIGNMENTS_VIEW",
                        "View My Subject Assignments",
                        "ACADEMIC",
                        "Allow teachers to view their own subject assignments"),
                new PermissionDefinition("CLASS_TEACHER_ASSIGN",
                        "Assign Class Teacher",
                        "ACADEMIC",
                        "Create class teacher assignments"),
                new PermissionDefinition("CLASS_TEACHER_VIEW",
                        "View Class Teacher Assignments",
                        "ACADEMIC",
                        "View class teacher assignments"),
                new PermissionDefinition("CLASS_TEACHER_UPDATE",
                        "Update Class Teacher Assignment",
                        "ACADEMIC",
                        "Update or deactivate class teacher assignments"),

                // Parent Management
                new PermissionDefinition("PARENT_VIEW",
                        "View Parents", "PARENT",
                        "View parent records"),
                new PermissionDefinition("PARENT_CREATE",
                        "Create Parent", "PARENT",
                        "Create parent records"),
                new PermissionDefinition("PARENT_UPDATE",
                        "Update Parent", "PARENT",
                        "Update parent information"),
                new PermissionDefinition("PARENT_STUDENT_LINK",
                        "Manage Parent Student Links", "PARENT",
                        "Link, change or unlink students from parents"),

                // Course Enrollment
                new PermissionDefinition("ENROLLMENT_VIEW",
                        "View Enrollments", "ACADEMIC",
                        "View course enrollments"),
                new PermissionDefinition("ENROLLMENT_CREATE",
                        "Create Enrollment", "ACADEMIC",
                        "Create course enrollments"),
                new PermissionDefinition("ENROLLMENT_UPDATE",
                        "Update Enrollment", "ACADEMIC",
                        "Update course enrollments"),
                new PermissionDefinition("ENROLLMENT_DEACTIVATE",
                        "Deactivate Enrollment", "ACADEMIC",
                        "Deactivate course enrollments"),

                // Accounts and Fee Management
                new PermissionDefinition("FEE_STRUCTURE_DEACTIVATE",
                        "Deactivate Fee Structure", "ACCOUNTS",
                        "Deactivate fee structures"),
                new PermissionDefinition("FEE_STRUCTURE_ASSIGN",
                        "Assign Fee Structure", "ACCOUNTS",
                        "Assign fee structures to students"),
                new PermissionDefinition("FEE_CONCESSION_VIEW",
                        "View Fee Concessions", "ACCOUNTS",
                        "View pending fee concession requests"),
                new PermissionDefinition("FEE_CONCESSION_REQUEST",
                        "Request Fee Concession", "ACCOUNTS",
                        "Submit own fee concession request"),
                new PermissionDefinition("FEE_PAYMENT_RECORD_OFFLINE",
                        "Record Offline Fee Payment", "ACCOUNTS",
                        "Record cash, bank transfer, UPI, or cheque fee payments"),

                // Attendance Management
                new PermissionDefinition("ATTENDANCE_UPDATE",
                        "Update Attendance", "ATTENDANCE",
                        "Update attendance records"),
                new PermissionDefinition("ATTENDANCE_DELETE",
                        "Delete Attendance", "ATTENDANCE",
                        "Delete attendance records"),

                // Examination
                new PermissionDefinition("EXAM_SESSION_VIEW",
                        "View Examination Sessions", "EXAMINATION",
                        "View available examination sessions"),
                new PermissionDefinition("EXAM_RESULT_VIEW_OWN",
                        "View Own Exam Results", "EXAMINATION",
                        "View own examination results"),
                new PermissionDefinition("EXAM_ELIGIBILITY_VIEW_OWN",
                        "View Own Exam Eligibility", "EXAMINATION",
                        "View own examination fee eligibility"),
                new PermissionDefinition("EXAM_FORM_VIEW_OWN",
                        "View Own Exam Forms", "EXAMINATION",
                        "View own submitted examination forms"),
                new PermissionDefinition("HALL_TICKET_VIEW_OWN",
                        "View Own Hall Tickets", "EXAMINATION",
                        "View own published hall tickets"),
                new PermissionDefinition("EXAM_RESULT_ENTRY_VIEW",
                        "View Assigned Exam Results", "EXAMINATION",
                        "View assigned examinations, eligible students, and entered marks"),
                new PermissionDefinition("EXAM_RESULT_ENTRY_CREATE",
                        "Enter Exam Marks", "EXAMINATION",
                        "Enter examination marks for eligible students"),
                new PermissionDefinition("EXAM_RESULT_ENTRY_UPDATE",
                        "Update Draft Exam Marks", "EXAMINATION",
                        "Update draft or rejected examination marks"),
                new PermissionDefinition("EXAM_RESULT_ENTRY_SUBMIT",
                        "Submit Exam Results", "EXAMINATION",
                        "Submit completed examination marks for admin review"),
                new PermissionDefinition("EXAM_RESULT_CORRECTION_VIEW",
                        "View Result Correction Requests", "EXAMINATION",
                        "View registered examination result correction requests"),
                new PermissionDefinition("EXAM_RESULT_CORRECTION_REGISTER",
                        "Register Result Correction Request", "EXAMINATION",
                        "Register offline examination result correction requests"),
                new PermissionDefinition("EXAM_RESULT_CORRECTION_REVIEW_VIEW",
                        "View Result Correction Review Queue", "EXAMINATION",
                        "View examination result correction requests awaiting review"),
                new PermissionDefinition("EXAM_RESULT_CORRECTION_REVIEW_MANAGE",
                        "Manage Result Correction Reviews", "EXAMINATION",
                        "Start review, approve, and reject examination result correction requests"),
                new PermissionDefinition("EXAM_RESULT_CORRECTION_MANAGE",
                        "Correct Published Exam Results", "EXAMINATION",
                        "Update published examination results for approved correction requests"),

                // Student Self-Service
                new PermissionDefinition("TIMETABLE_VIEW_OWN",
                        "View Own Timetable", "STUDENT",
                        "View own timetable"),
                new PermissionDefinition("LEAVE_REQUEST_VIEW_OWN",
                        "View Own Leave Requests", "STUDENT",
                        "View own leave requests"),
                new PermissionDefinition("LEAVE_REQUEST_SUBMIT_OWN",
                        "Submit Own Leave Request", "STUDENT",
                        "Submit own student leave request"),
                new PermissionDefinition("ACADEMIC_YEAR_VIEW",
                        "View Academic Years", "ACADEMIC",
                        "View available academic years"),

                // Parent Self-Service
                new PermissionDefinition("CHILD_EXAM_RESULT_VIEW",
                        "View Child Exam Results", "PARENT",
                        "View linked child's examination results"),
                new PermissionDefinition("CHILD_ASSIGNMENT_VIEW",
                        "View Child Assignments", "PARENT",
                        "View linked child's assignments"),
                new PermissionDefinition("CHILD_LECTURE_NOTE_VIEW",
                        "View Child Lecture Notes", "PARENT",
                        "View linked child's lecture notes"),
                new PermissionDefinition("CHILD_TIMETABLE_VIEW",
                        "View Child Timetable", "PARENT",
                        "View linked child's timetable"),
                new PermissionDefinition("CHILD_LEAVE_REQUEST_VIEW",
                        "View Child Leave Requests", "PARENT",
                        "View linked child's leave requests")
        );
    }

    private Map<String, List<String>> defaultRolePermissions() {

        Map<String, List<String>> mappings = new HashMap<>();

        // PRINCIPAL
        mappings.put("PRINCIPAL", List.of(
                "USER_VIEW",
                "STUDENT_VIEW",
                "ADMISSION_CATEGORY_MANAGE",
                "TEACHER_VIEW",
                "DEPARTMENT_VIEW",
                "COURSE_VIEW",
                "ATTENDANCE_VIEW",
                "FEE_REPORT_VIEW",
                "FEE_CONCESSION_RULE_VIEW",
                "FEE_CONCESSION_RULE_MANAGE",
                "EXAM_FORM_VIEW",
                "EXAM_FORM_REVIEW",
                "EXAM_SESSION_VIEW",
                "EXAM_SUBJECT_HISTORY_VIEW",
                "EXAM_RESULT_REVIEW_VIEW",
                "EXAM_RESULT_REVIEW_APPROVE",
                "EXAM_RESULT_REVIEW_REJECT",
                "EXAM_RESULT_PUBLISH_VIEW",
                "EXAM_RESULT_PUBLISH",
                "EXAM_RESULT_CORRECTION_VIEW",
                "EXAM_RESULT_CORRECTION_MANAGE",
                "EXAM_RESULT_CORRECTION_REVIEW_VIEW",
                "EXAM_RESULT_CORRECTION_REVIEW_MANAGE",
                "NOTICE_VIEW",
                "NOTICE_PUBLISH",
                "SEMESTER_OFFERING_VIEW",
                "ENROLLMENT_VIEW"
        ));

        // OFFICE ADMIN
        mappings.put("OFFICE_ADMIN", List.of(
                "USER_CREATE",
                "USER_VIEW",
                "USER_UPDATE",
                "STUDENT_CREATE",
                "STUDENT_VIEW",
                "STUDENT_UPDATE",
                "ADMISSION_CATEGORY_MANAGE",
                "FEE_CONCESSION_RULE_VIEW",
                "TEACHER_CREATE",
                "TEACHER_VIEW",
                "TEACHER_UPDATE",
                "DEPARTMENT_CREATE",
                "DEPARTMENT_VIEW",
                "DEPARTMENT_UPDATE",
                "DEPARTMENT_STATUS_MANAGE",
                "COURSE_CREATE",
                "COURSE_VIEW",
                "COURSE_UPDATE",
                "COURSE_STATUS_MANAGE",
                "SEMESTER_OFFERING_VIEW",
                "SEMESTER_OFFERING_CREATE",
                "SEMESTER_OFFERING_UPDATE",
                "SEMESTER_OFFERING_MANAGE",
                "SEMESTER_SUBJECT_VIEW",
                "SEMESTER_SUBJECT_ASSIGN",
                "SEMESTER_SUBJECT_DEACTIVATE",
                "TEACHER_ASSIGNMENT_VIEW",
                "TEACHER_ASSIGNMENT_CREATE",
                "TEACHER_ASSIGNMENT_UPDATE",
                "TEACHER_ASSIGNMENT_DEACTIVATE",
                "PARENT_VIEW",
                "PARENT_CREATE",
                "PARENT_UPDATE",
                "PARENT_STUDENT_LINK",
                "ENROLLMENT_VIEW",
                "ENROLLMENT_CREATE",
                "ENROLLMENT_UPDATE",
                "ENROLLMENT_DEACTIVATE",
                "NOTICE_CREATE",
                "NOTICE_VIEW"
        ));

        // ACCOUNTS OFFICER
        mappings.put("ACCOUNTS_OFFICER", List.of(
                "FEE_STRUCTURE_CREATE",
                "FEE_STRUCTURE_UPDATE",
                "FEE_STRUCTURE_VIEW",
                "FEE_STRUCTURE_DEACTIVATE",
                "FEE_STRUCTURE_ASSIGN",
                "FEE_VIEW",
                "PAYMENT_VIEW",
                "FEE_CONCESSION_VIEW",
                "FEE_CONCESSION_APPROVE",
                "FEE_REPORT_VIEW",
                "FEE_CONCESSION_RULE_VIEW",
                "FEE_CONCESSION_RULE_MANAGE",
                "FEE_PAYMENT_RECORD_OFFLINE"
        ));

        // ACCOUNTS STAFF
        mappings.put("ACCOUNTS_STAFF", List.of(
                "FEE_STRUCTURE_VIEW",
                "FEE_VIEW",
                "PAYMENT_VIEW",
                "FEE_REPORT_VIEW",
                "FEE_CONCESSION_RULE_VIEW",
                "FEE_PAYMENT_RECORD_OFFLINE"
        ));

        // EXAM OFFICER
        mappings.put("EXAM_OFFICER", List.of(
                "EXAM_SESSION_MANAGE",
                "EXAM_SESSION_VIEW",
                "EXAM_FORM_VIEW",
                "EXAM_FORM_REVIEW",
                "EXAM_SUBJECT_CORRECT",
                "EXAM_SUBJECT_HISTORY_VIEW",
                "EXAM_RESULT_REVIEW_VIEW",
                "EXAM_RESULT_REVIEW_APPROVE",
                "EXAM_RESULT_REVIEW_REJECT",
                "EXAM_RESULT_PUBLISH_VIEW",
                "EXAM_RESULT_PUBLISH",
                "EXAM_RESULT_CORRECTION_VIEW",
                "EXAM_RESULT_CORRECTION_REGISTER",
                "EXAM_RESULT_CORRECTION_MANAGE",
                "EXAM_RESULT_CORRECTION_REVIEW_VIEW",
                "EXAM_RESULT_CORRECTION_REVIEW_MANAGE"
        ));

        // EXAM STAFF
        mappings.put("EXAM_STAFF", List.of(
                "EXAM_SESSION_VIEW",
                "EXAM_FORM_VIEW",
                "EXAM_SUBJECT_HISTORY_VIEW",
                "EXAM_RESULT_REVIEW_VIEW",
                "EXAM_RESULT_PUBLISH_VIEW",
                "EXAM_RESULT_CORRECTION_VIEW",
                "EXAM_RESULT_CORRECTION_REGISTER",
                "EXAM_RESULT_CORRECTION_REVIEW_VIEW"
        ));

        // DEPARTMENT ADMIN
        mappings.put("DEPARTMENT_ADMIN", List.of(
                "STUDENT_VIEW",
                "STUDENT_UPDATE",
                "TEACHER_VIEW",
                "DEPARTMENT_VIEW",
                "COURSE_VIEW",
                "COURSE_UPDATE",
                "ATTENDANCE_VIEW",
                "ATTENDANCE_MARK",
                "ASSIGNMENT_VIEW",
                "LECTURE_NOTE_VIEW",
                "NOTICE_CREATE",
                "NOTICE_VIEW",
                "SEMESTER_OFFERING_VIEW",
                "SEMESTER_SUBJECT_VIEW",
                "TEACHER_ASSIGNMENT_VIEW",
                "ENROLLMENT_VIEW"
        ));

        // HOD
        mappings.put("HOD", List.of(
                "STUDENT_VIEW",
                "TEACHER_VIEW",
                "COURSE_VIEW",
                "ATTENDANCE_VIEW",
                "ATTENDANCE_MARK",
                "ASSIGNMENT_CREATE",
                "ASSIGNMENT_VIEW",
                "LECTURE_NOTE_CREATE",
                "LECTURE_NOTE_VIEW",
                "NOTICE_CREATE",
                "NOTICE_PUBLISH",
                "NOTICE_VIEW",
                "SEMESTER_OFFERING_VIEW",
                "SEMESTER_SUBJECT_VIEW",
                "TEACHER_ASSIGNMENT_VIEW",
                "ENROLLMENT_VIEW"
        ));

        // CLASS COORDINATOR
        mappings.put("CLASS_COORDINATOR", List.of(
                "STUDENT_VIEW",
                "ATTENDANCE_VIEW",
                "ATTENDANCE_MARK",
                "ASSIGNMENT_VIEW",
                "LECTURE_NOTE_VIEW",
                "NOTICE_VIEW",
                "ENROLLMENT_VIEW"
        ));

        // TEACHER
        mappings.put("TEACHER", List.of(
                "STUDENT_VIEW",
                "ATTENDANCE_MARK",
                "ATTENDANCE_VIEW",
                "ATTENDANCE_UPDATE",
                "ASSIGNMENT_CREATE",
                "ASSIGNMENT_VIEW",
                "ASSIGNMENT_UPDATE",
                "TEACHER_SUBMISSION_VIEW",
                "TEACHER_SUBMISSION_GRADE",
                "LECTURE_NOTE_CREATE",
                "LECTURE_NOTE_VIEW",
                "TEACHER_MY_ASSIGNMENTS_VIEW",
                "TEACHER_LEAVE_VIEW",
                "TEACHER_LEAVE_DECIDE",
                "EXAM_RESULT_ENTRY_VIEW",
                "EXAM_RESULT_ENTRY_CREATE",
                "EXAM_RESULT_ENTRY_UPDATE",
                "EXAM_RESULT_ENTRY_SUBMIT"
        ));

        // STUDENT
        mappings.put("STUDENT", List.of(
                "STUDENT_PROFILE_VIEW_OWN",
                "ATTENDANCE_VIEW_OWN",
                "FEE_VIEW_OWN",
                "FEE_CONCESSION_REQUEST",
                "ASSIGNMENT_VIEW_OWN",
                "ASSIGNMENT_SUBMIT_OWN",
                "EXAM_RESULT_VIEW_OWN",
                "EXAM_ELIGIBILITY_VIEW_OWN",
                "EXAM_SESSION_VIEW",
                "EXAM_FORM_SUBMIT",
                "EXAM_FORM_VIEW_OWN",
                "HALL_TICKET_VIEW_OWN",
                "PAYMENT_INITIATE",
                "LECTURE_NOTE_VIEW",
                "TIMETABLE_VIEW_OWN",
                "LEAVE_REQUEST_VIEW_OWN",
                "LEAVE_REQUEST_SUBMIT_OWN",
                "ACADEMIC_YEAR_VIEW",
                "NOTICE_VIEW"
        ));

        // PARENT
        mappings.put("PARENT", List.of(
                "CHILD_PROFILE_VIEW",
                "CHILD_ATTENDANCE_VIEW",
                "CHILD_FEE_VIEW",
                "CHILD_EXAM_RESULT_VIEW",
                "CHILD_ASSIGNMENT_VIEW",
                "CHILD_LECTURE_NOTE_VIEW",
                "CHILD_TIMETABLE_VIEW",
                "CHILD_LEAVE_REQUEST_VIEW",
                "CHILD_NOTICE_VIEW",
                "CHILD_PAYMENT_INITIATE"
        ));

        return mappings;
    }
}
