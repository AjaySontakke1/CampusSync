package com.campussync.controller;

import com.campussync.config.SecurityConfig;
import com.campussync.dto.AcademicYearResponse;
import com.campussync.dto.AttendanceResponse;
import com.campussync.dto.StudentSubjectAttendanceResponse;
import com.campussync.repository.UserRepository;
import com.campussync.service.AuthorizationService;
import com.campussync.service.JwtService;
import com.campussync.service.StudentAttendanceService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(StudentAttendanceController.class)
@Import(SecurityConfig.class)
class StudentAttendanceControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private StudentAttendanceService attendanceService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private AuthorizationService authorizationService;

    @Test
    @WithMockUser(username = "student@campussync.edu", authorities = {"ROLE_STUDENT", "ATTENDANCE_VIEW_OWN"})
    void attendanceEndpoints_withOwnViewPermission_returnOk() throws Exception {
        when(attendanceService.getMyAttendance("student@campussync.edu"))
                .thenReturn(List.of(AttendanceResponse.builder().attendanceId(1L).build()));
        when(attendanceService.getSubjectWiseAttendance("student@campussync.edu", 10L))
                .thenReturn(List.of(StudentSubjectAttendanceResponse.builder().subjectId(5L).build()));

        mockMvc.perform(get("/api/student/attendance"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].attendanceId").value(1L));

        mockMvc.perform(get("/api/student/attendance/summary").param("academicYearId", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].subjectId").value(5L));
    }

    @Test
    @WithMockUser(authorities = {"ROLE_STUDENT", "ACADEMIC_YEAR_VIEW"})
    void attendanceEndpoints_withoutOwnViewPermission_returnForbidden() throws Exception {
        mockMvc.perform(get("/api/student/attendance"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/student/attendance/summary").param("academicYearId", "10"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(authorities = {"ROLE_STUDENT", "ACADEMIC_YEAR_VIEW"})
    void academicYearsEndpoint_withAcademicYearViewPermission_returnsOk() throws Exception {
        when(attendanceService.getAvailableAcademicYears())
                .thenReturn(List.of(AcademicYearResponse.builder().academicYearId(1L).name("2026-2027").build()));

        mockMvc.perform(get("/api/student/attendance/academic-years"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].academicYearId").value(1L));
    }

    @Test
    @WithMockUser(authorities = {"ROLE_STUDENT", "ATTENDANCE_VIEW_OWN"})
    void academicYearsEndpoint_withoutAcademicYearViewPermission_returnsForbidden() throws Exception {
        mockMvc.perform(get("/api/student/attendance/academic-years"))
                .andExpect(status().isForbidden());
    }
}
