package com.campussync.config;

import com.campussync.controller.AdminDepartmentController;
import com.campussync.controller.StudentAttendanceController;
import com.campussync.entity.User;
import com.campussync.enums.Role;
import com.campussync.repository.UserRepository;
import com.campussync.service.AuthorizationService;
import com.campussync.service.DepartmentService;
import com.campussync.service.JwtService;
import com.campussync.service.StudentAttendanceService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({AdminDepartmentController.class, StudentAttendanceController.class})
@Import({SecurityConfig.class, JwtService.class})
@TestPropertySource(properties = {
        "jwt.secret=dGhpcy1pcy1hLXZlcnktbG9uZy0yNTYtYml0LXNlY3JldC1rZXktZm9yLXRlc3Rpbmctb25seQ==",
        "jwt.expiration-ms=900000"
})
class JwtAuthenticationFilterTest {

    private static final String SECRET =
            "dGhpcy1pcy1hLXZlcnktbG9uZy0yNTYtYml0LXNlY3JldC1rZXktZm9yLXRlc3Rpbmctb25seQ==";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private DepartmentService departmentService;

    @MockitoBean
    private StudentAttendanceService studentAttendanceService;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private AuthorizationService authorizationService;

    private User activeVerifiedUser() {
        return User.builder()
                .id(1L)
                .username("admin")
                .email("admin@campussync.edu")
                .firstName("Super")
                .lastName("Admin")
                .role(Role.ADMIN)
                .active(true)
                .emailVerified(true)
                .build();
    }

    @Test
    void validJwt_withPermission_returnsOk() throws Exception {
        User user = activeVerifiedUser();
        String token = jwtService.generateAccessToken(user);

        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(authorizationService.loadAuthorities(user))
                .thenReturn(Set.of(
                        new SimpleGrantedAuthority("ROLE_SUPER_ADMIN"),
                        new SimpleGrantedAuthority("DEPARTMENT_VIEW")));
        when(departmentService.searchDepartments(any(), any(), anyInt(), anyInt()))
                .thenReturn(Page.empty());

        mockMvc.perform(get("/api/admin/departments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void expiredJwt_returnsUnauthorized() throws Exception {
        JwtService expiredJwtService = new JwtService(SECRET, -1000L);
        String expiredToken = expiredJwtService.generateAccessToken(activeVerifiedUser());

        mockMvc.perform(get("/api/admin/departments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + expiredToken))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void invalidJwt_returnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/admin/departments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer invalid.jwt.token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void missingJwt_onProtectedEndpoint_returnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/admin/departments"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void inactiveUser_returnsUnauthorized() throws Exception {
        User inactiveUser = activeVerifiedUser();
        inactiveUser.setActive(false);
        String token = jwtService.generateAccessToken(inactiveUser);

        when(userRepository.findByEmail(inactiveUser.getEmail())).thenReturn(Optional.of(inactiveUser));

        mockMvc.perform(get("/api/admin/departments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unverifiedEmail_returnsUnauthorized() throws Exception {
        User unverifiedUser = activeVerifiedUser();
        unverifiedUser.setEmailVerified(false);
        String token = jwtService.generateAccessToken(unverifiedUser);

        when(userRepository.findByEmail(unverifiedUser.getEmail())).thenReturn(Optional.of(unverifiedUser));

        mockMvc.perform(get("/api/admin/departments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void validJwt_withoutRequiredPermission_returnsForbidden() throws Exception {
        User user = activeVerifiedUser();
        String token = jwtService.generateAccessToken(user);

        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(authorizationService.loadAuthorities(user))
                .thenReturn(Set.of(new SimpleGrantedAuthority("ROLE_SUPER_ADMIN")));

        mockMvc.perform(get("/api/admin/departments")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void studentAttendance_withAndWithoutPermission_andInvalidToken() throws Exception {
        User student = User.builder()
                .id(2L)
                .username("student")
                .email("student@campussync.edu")
                .firstName("Test")
                .lastName("Student")
                .role(Role.STUDENT)
                .active(true)
                .emailVerified(true)
                .build();
        String token = jwtService.generateAccessToken(student);

        when(userRepository.findByEmail(student.getEmail())).thenReturn(Optional.of(student));
        when(studentAttendanceService.getMyAttendance(student.getEmail())).thenReturn(List.of());

        when(authorizationService.loadAuthorities(student))
                .thenReturn(Set.of(
                        new SimpleGrantedAuthority("ROLE_STUDENT"),
                        new SimpleGrantedAuthority("ATTENDANCE_VIEW_OWN")));

        mockMvc.perform(get("/api/student/attendance")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk());

        when(authorizationService.loadAuthorities(student))
                .thenReturn(Set.of(new SimpleGrantedAuthority("ROLE_STUDENT")));

        mockMvc.perform(get("/api/student/attendance")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/student/attendance")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer bad.token.value"))
                .andExpect(status().isUnauthorized());
    }
}
