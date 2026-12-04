package com.campussync.controller;

import com.campussync.config.SecurityConfig;
import com.campussync.dto.response.TeacherSubjectAssignmentResponse;
import com.campussync.repository.UserRepository;
import com.campussync.service.AuthorizationService;
import com.campussync.service.JwtService;
import com.campussync.service.TeacherSubjectAssignmentService;

import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TeacherSubjectAssignmentController.class)
@Import(SecurityConfig.class)
class TeacherSubjectAssignmentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TeacherSubjectAssignmentService assignmentService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private AuthorizationService authorizationService;

    @Test
    @WithMockUser(username = "teacherA@campussync.edu", authorities = {"ROLE_TEACHER", "TEACHER_MY_ASSIGNMENTS_VIEW"})
    void getMyAssignments_asTeacherA_passesTeacherAEmailAndReturnsOnlyTeacherAAssignments() throws Exception {
        TeacherSubjectAssignmentResponse response = TeacherSubjectAssignmentResponse.builder()
                .assignmentId(100L)
                .teacherId(1L)
                .teacherName("Alice Smith")
                .subjectName("Data Structures")
                .division("A")
                .active(true)
                .build();

        when(assignmentService.getMyAssignments("teacherA@campussync.edu"))
                .thenReturn(List.of(response));

        // Even if an arbitrary query parameter is supplied, the controller always scopes by authenticated email.
        mockMvc.perform(get("/api/teacher/assignments/my").param("teacherId", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].assignmentId").value(100L))
                .andExpect(jsonPath("$[0].teacherId").value(1L));

        verify(assignmentService).getMyAssignments("teacherA@campussync.edu");
    }

    @Test
    @WithMockUser(username = "student@campussync.edu", authorities = {"ROLE_STUDENT", "STUDENT_PROFILE_VIEW_OWN"})
    void getMyAssignments_withoutPermission_returnsForbidden() throws Exception {
        mockMvc.perform(get("/api/teacher/assignments/my"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(assignmentService);
    }

    @Test
    void getMyAssignments_unauthenticated_returnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/teacher/assignments/my"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(assignmentService);
    }

    @Test
    @WithMockUser(username = "missing@campussync.edu", authorities = {"ROLE_TEACHER", "TEACHER_MY_ASSIGNMENTS_VIEW"})
    void getMyAssignments_whenTeacherProfileMissing_returnsNotFound() throws Exception {
        when(assignmentService.getMyAssignments("missing@campussync.edu"))
                .thenThrow(new EntityNotFoundException("Teacher profile not found"));

        mockMvc.perform(get("/api/teacher/assignments/my"))
                .andExpect(status().isNotFound());
    }
}
