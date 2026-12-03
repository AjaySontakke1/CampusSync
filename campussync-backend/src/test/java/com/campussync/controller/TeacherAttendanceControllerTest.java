package com.campussync.controller;

import com.campussync.config.SecurityConfig;
import com.campussync.dto.AttendanceResponse;
import com.campussync.dto.AttendanceStudentResponse;
import com.campussync.dto.AttendanceSummaryResponse;
import com.campussync.dto.BulkAttendanceRequest;
import com.campussync.dto.MarkAttendanceRequest;
import com.campussync.dto.StudentAttendanceRequest;
import com.campussync.dto.UpdateAttendanceRequest;
import com.campussync.entity.AcademicYear;
import com.campussync.entity.Attendance;
import com.campussync.entity.Student;
import com.campussync.entity.Subject;
import com.campussync.entity.Teacher;
import com.campussync.enums.AttendanceStatus;
import com.campussync.repository.UserRepository;
import com.campussync.service.AuthorizationService;
import com.campussync.service.JwtService;
import com.campussync.service.TeacherAttendanceService;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TeacherAttendanceController.class)
@Import(SecurityConfig.class)
class TeacherAttendanceControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private TeacherAttendanceService attendanceService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private AuthorizationService authorizationService;

    private Attendance sampleAttendance() {
        Student student = new Student();
        student.setStudentId(10L);

        Subject subject = new Subject();
        subject.setSubjectId(5L);

        Teacher teacher = new Teacher();
        teacher.setTeacherId(2L);

        AcademicYear academicYear = new AcademicYear();
        academicYear.setAcademicYearId(1L);

        return Attendance.builder()
                .attendanceId(100L)
                .student(student)
                .subject(subject)
                .teacher(teacher)
                .academicYear(academicYear)
                .attendanceDate(LocalDate.now())
                .status(AttendanceStatus.PRESENT)
                .remarks("On time")
                .build();
    }

    @Test
    @WithMockUser(username = "teacher@campussync.edu", authorities = {"ROLE_TEACHER", "ATTENDANCE_MARK"})
    void markAttendanceEndpoints_withMarkPermission_succeed() throws Exception {
        MarkAttendanceRequest markRequest = MarkAttendanceRequest.builder()
                .studentId(10L)
                .subjectId(5L)
                .academicYearId(1L)
                .attendanceDate(LocalDate.now())
                .status(AttendanceStatus.PRESENT)
                .remarks("On time")
                .build();

        when(attendanceService.markAttendance(eq("teacher@campussync.edu"), any(MarkAttendanceRequest.class)))
                .thenReturn(sampleAttendance());

        mockMvc.perform(post("/api/teacher/attendance")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(markRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.attendanceId").value(100L));

        when(attendanceService.getStudentsForAttendance("teacher@campussync.edu", 1L))
                .thenReturn(List.of(AttendanceStudentResponse.builder().studentId(10L).build()));

        mockMvc.perform(get("/api/teacher/attendance/students").param("assignmentId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].studentId").value(10L));

        BulkAttendanceRequest bulkRequest = BulkAttendanceRequest.builder()
                .assignmentId(1L)
                .attendanceDate(LocalDate.now())
                .attendanceRecords(List.of(
                        StudentAttendanceRequest.builder()
                                .studentId(10L)
                                .status(AttendanceStatus.PRESENT)
                                .build()))
                .build();

        when(attendanceService.markBulkAttendance(eq("teacher@campussync.edu"), any(BulkAttendanceRequest.class)))
                .thenReturn(List.of(AttendanceResponse.builder().attendanceId(100L).build()));

        mockMvc.perform(post("/api/teacher/attendance/bulk")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(bulkRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$[0].attendanceId").value(100L));
    }

    @Test
    @WithMockUser(authorities = {"ROLE_TEACHER", "ATTENDANCE_VIEW"})
    void markAttendanceEndpoints_withoutMarkPermission_returnForbidden() throws Exception {
        MarkAttendanceRequest markRequest = MarkAttendanceRequest.builder()
                .studentId(10L)
                .subjectId(5L)
                .academicYearId(1L)
                .attendanceDate(LocalDate.now())
                .status(AttendanceStatus.PRESENT)
                .build();

        mockMvc.perform(post("/api/teacher/attendance")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(markRequest)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/teacher/attendance/students").param("assignmentId", "1"))
                .andExpect(status().isForbidden());

        BulkAttendanceRequest bulkRequest = BulkAttendanceRequest.builder()
                .assignmentId(1L)
                .attendanceDate(LocalDate.now())
                .attendanceRecords(List.of(
                        StudentAttendanceRequest.builder()
                                .studentId(10L)
                                .status(AttendanceStatus.PRESENT)
                                .build()))
                .build();

        mockMvc.perform(post("/api/teacher/attendance/bulk")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(bulkRequest)))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "teacher@campussync.edu", authorities = {"ROLE_TEACHER", "ATTENDANCE_VIEW"})
    void viewAttendanceEndpoints_withViewPermission_succeed() throws Exception {
        LocalDate today = LocalDate.now();
        AttendanceResponse response = AttendanceResponse.builder().attendanceId(100L).build();
        AttendanceSummaryResponse summary = AttendanceSummaryResponse.builder().subjectId(5L).totalStudents(1L).build();

        when(attendanceService.getAttendanceByDate("teacher@campussync.edu", today)).thenReturn(List.of(response));
        when(attendanceService.getAttendanceBySubject("teacher@campussync.edu", 5L, today)).thenReturn(List.of(response));
        when(attendanceService.getAttendanceSummary("teacher@campussync.edu", 5L, today)).thenReturn(summary);

        mockMvc.perform(get("/api/teacher/attendance").param("date", today.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].attendanceId").value(100L));

        mockMvc.perform(get("/api/teacher/attendance/subject/5").param("date", today.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].attendanceId").value(100L));

        mockMvc.perform(get("/api/teacher/attendance/summary")
                        .param("subjectId", "5")
                        .param("date", today.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subjectId").value(5L));
    }

    @Test
    @WithMockUser(authorities = {"ROLE_TEACHER", "ATTENDANCE_MARK"})
    void viewAttendanceEndpoints_withoutViewPermission_returnForbidden() throws Exception {
        LocalDate today = LocalDate.now();

        mockMvc.perform(get("/api/teacher/attendance").param("date", today.toString()))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/teacher/attendance/subject/5").param("date", today.toString()))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/teacher/attendance/summary")
                        .param("subjectId", "5")
                        .param("date", today.toString()))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "teacher@campussync.edu", authorities = {"ROLE_TEACHER", "ATTENDANCE_UPDATE"})
    void updateAttendance_withUpdatePermission_returnsOk() throws Exception {
        UpdateAttendanceRequest request = UpdateAttendanceRequest.builder()
                .status(AttendanceStatus.ABSENT)
                .remarks("Updated")
                .build();

        when(attendanceService.updateAttendance(eq("teacher@campussync.edu"), eq(100L), any(UpdateAttendanceRequest.class)))
                .thenReturn(sampleAttendance());

        mockMvc.perform(put("/api/teacher/attendance/100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.attendanceId").value(100L));
    }

    @Test
    @WithMockUser(authorities = {"ROLE_TEACHER", "ATTENDANCE_VIEW"})
    void updateAttendance_withoutUpdatePermission_returnsForbidden() throws Exception {
        UpdateAttendanceRequest request = UpdateAttendanceRequest.builder()
                .status(AttendanceStatus.ABSENT)
                .build();

        mockMvc.perform(put("/api/teacher/attendance/100")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "teacher@campussync.edu", authorities = {"ROLE_TEACHER", "ATTENDANCE_DELETE"})
    void deleteAttendance_withDeletePermission_returnsNoContent() throws Exception {
        doNothing().when(attendanceService).deleteAttendance("teacher@campussync.edu", 100L);

        mockMvc.perform(delete("/api/teacher/attendance/100"))
                .andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser(authorities = {"ROLE_TEACHER", "ATTENDANCE_MARK", "ATTENDANCE_VIEW", "ATTENDANCE_UPDATE"})
    void deleteAttendance_withoutDeletePermission_returnsForbidden() throws Exception {
        mockMvc.perform(delete("/api/teacher/attendance/100"))
                .andExpect(status().isForbidden());
    }
}
