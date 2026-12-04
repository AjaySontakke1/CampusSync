package com.campussync.config;

import com.campussync.controller.AdminDepartmentController;
import com.campussync.controller.StudentController;
import com.campussync.controller.TeacherAttendanceController;
import com.campussync.repository.UserRepository;
import com.campussync.service.AuthorizationService;
import com.campussync.service.DepartmentService;
import com.campussync.service.ExaminationFormService;
import com.campussync.service.ExaminationSessionService;
import com.campussync.service.FeeConcessionService;
import com.campussync.service.JwtService;
import com.campussync.service.StudentService;
import com.campussync.service.TeacherAttendanceService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({
        AdminDepartmentController.class,
        TeacherAttendanceController.class,
        StudentController.class
})
@Import(SecurityConfig.class)
class SecurityConfigAuthorizationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DepartmentService departmentService;

    @MockitoBean
    private TeacherAttendanceService teacherAttendanceService;

    @MockitoBean
    private StudentService studentService;

    @MockitoBean
    private FeeConcessionService feeConcessionService;

    @MockitoBean
    private ExaminationFormService examinationFormService;

    @MockitoBean
    private ExaminationSessionService examinationSessionService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private AuthorizationService authorizationService;

    @Test
    @WithMockUser(authorities = {"ROLE_SUPER_ADMIN", "DEPARTMENT_VIEW"})
    void superAdmin_withDepartmentView_canAccessAdminEndpoint() throws Exception {
        when(departmentService.searchDepartments(any(), any(), anyInt(), anyInt()))
                .thenReturn(Page.empty());

        mockMvc.perform(get("/api/admin/departments"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(authorities = {"ROLE_PRINCIPAL", "DEPARTMENT_VIEW"})
    void principal_withDepartmentView_canAccessAdminEndpoint() throws Exception {
        when(departmentService.searchDepartments(any(), any(), anyInt(), anyInt()))
                .thenReturn(Page.empty());

        mockMvc.perform(get("/api/admin/departments"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(username = "teacher@campussync.edu", authorities = {"ROLE_TEACHER", "ATTENDANCE_VIEW"})
    void teacher_withAttendanceView_canAccessTeacherEndpoint() throws Exception {
        when(teacherAttendanceService.getAttendanceByDate(any(), any()))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/teacher/attendance").param("date", LocalDate.now().toString()))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(authorities = {"ROLE_STUDENT", "STUDENT_PROFILE_VIEW_OWN", "NOTICE_VIEW"})
    void student_withoutAdminPermission_cannotAccessAdminEndpoint() throws Exception {
        mockMvc.perform(get("/api/admin/departments"))
                .andExpect(status().isForbidden());
    }

    @Test
    void unauthenticatedRequest_toProtectedEndpoint_returnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/admin/departments"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(authorities = {"ROLE_PRINCIPAL"})
    void authenticatedUser_withoutRequiredPermission_returnsForbidden() throws Exception {
        mockMvc.perform(get("/api/admin/departments"))
                .andExpect(status().isForbidden());
    }
}
