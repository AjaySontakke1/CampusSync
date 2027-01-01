package com.campussync.controller;

import com.campussync.config.SecurityConfig;
import com.campussync.dto.AnnouncementResponseDTO;
import com.campussync.dto.AssignmentProgressDTO;
import com.campussync.dto.AttendanceResponseDTO;
import com.campussync.dto.ExamResultResponseDTO;
import com.campussync.dto.FeeResponseDTO;
import com.campussync.dto.LeaveRequestResponseDTO;
import com.campussync.dto.LectureNoteResponseDTO;
import com.campussync.dto.StudentResponseDTO;
import com.campussync.dto.TimetableResponseDTO;
import com.campussync.dto.response.ParentChildFeeDetailsResponseDTO;
import com.campussync.dto.response.TuitionPaymentDetailsResponseDTO;
import com.campussync.dto.response.TuitionPaymentReceiptResponseDTO;
import com.campussync.repository.UserRepository;
import com.campussync.service.AuthorizationService;
import com.campussync.service.JwtService;
import com.campussync.service.ParentService;
import com.campussync.service.TuitionPaymentReceiptPdfService;
import com.campussync.service.TuitionPaymentService;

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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ParentController.class)
@Import(SecurityConfig.class)
class ParentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ParentService parentService;

    @MockitoBean
    private TuitionPaymentService tuitionPaymentService;

    @MockitoBean
    private TuitionPaymentReceiptPdfService tuitionPaymentReceiptPdfService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private AuthorizationService authorizationService;

    @Test
    @WithMockUser(username = "parent@campussync.edu", authorities = {
            "ROLE_PARENT",
            "CHILD_PROFILE_VIEW",
            "CHILD_ATTENDANCE_VIEW",
            "CHILD_EXAM_RESULT_VIEW",
            "CHILD_FEE_VIEW",
            "CHILD_ASSIGNMENT_VIEW",
            "CHILD_LECTURE_NOTE_VIEW",
            "CHILD_TIMETABLE_VIEW",
            "CHILD_NOTICE_VIEW",
            "CHILD_LEAVE_REQUEST_VIEW"
    })
    void allParentEndpoints_withVerifiedSeedPermissions_returnOk() throws Exception {
        when(parentService.getMyStudents("parent@campussync.edu"))
                .thenReturn(List.of(new StudentResponseDTO()));
        when(parentService.getMyStudent("parent@campussync.edu", 1L))
                .thenReturn(new StudentResponseDTO());
        when(parentService.getChildAttendance("parent@campussync.edu", 1L))
                .thenReturn(new AttendanceResponseDTO());
        when(parentService.getChildExamResults("parent@campussync.edu", 1L))
                .thenReturn(List.of(new ExamResultResponseDTO()));
        when(parentService.getChildFees("parent@campussync.edu", 1L))
                .thenReturn(List.of(new FeeResponseDTO()));
        when(parentService.getMyChildrenFeeDetails("parent@campussync.edu"))
                .thenReturn(List.of(new ParentChildFeeDetailsResponseDTO()));
        when(parentService.getChildAssignmentProgress("parent@campussync.edu", 1L))
                .thenReturn(List.of(new AssignmentProgressDTO()));
        when(parentService.getChildLectureNotes("parent@campussync.edu", 1L))
                .thenReturn(List.of(new LectureNoteResponseDTO()));
        when(parentService.getChildTimetable("parent@campussync.edu", 1L))
                .thenReturn(List.of(new TimetableResponseDTO()));
        when(parentService.getActiveAnnouncements("parent@campussync.edu"))
                .thenReturn(List.of(new AnnouncementResponseDTO()));
        when(parentService.getChildLeaveRequests("parent@campussync.edu", 1L))
                .thenReturn(List.of(new LeaveRequestResponseDTO()));

        mockMvc.perform(get("/api/parent/students")).andExpect(status().isOk());
        mockMvc.perform(get("/api/parent/students/1")).andExpect(status().isOk());
        mockMvc.perform(get("/api/parent/students/1/attendance")).andExpect(status().isOk());
        mockMvc.perform(get("/api/parent/students/1/results")).andExpect(status().isOk());
        mockMvc.perform(get("/api/parent/students/1/fees")).andExpect(status().isOk());
        mockMvc.perform(get("/api/parent/children/fees")).andExpect(status().isOk());
        mockMvc.perform(get("/api/parent/students/1/assignments")).andExpect(status().isOk());
        mockMvc.perform(get("/api/parent/students/1/lecture-notes")).andExpect(status().isOk());
        mockMvc.perform(get("/api/parent/students/1/timetable")).andExpect(status().isOk());
        mockMvc.perform(get("/api/parent/announcements")).andExpect(status().isOk());
        mockMvc.perform(get("/api/parent/students/1/leave-requests")).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(authorities = {"ROLE_PARENT"})
    void allParentEndpoints_withoutPermissions_returnForbidden() throws Exception {
        mockMvc.perform(get("/api/parent/students")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/parent/students/1")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/parent/students/1/attendance")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/parent/students/1/results")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/parent/students/1/fees")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/parent/children/fees")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/parent/students/1/assignments")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/parent/students/1/lecture-notes")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/parent/students/1/timetable")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/parent/announcements")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/parent/students/1/leave-requests")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(
            username = "parent@campussync.edu",
            authorities = {"ROLE_PARENT", "CHILD_FEE_VIEW"}
    )
    void childTuitionPaymentEndpoints_withPermission_returnOk()
            throws Exception {

        when(parentService.getChildTuitionPaymentHistory(
                "parent@campussync.edu", 1L))
                .thenReturn(List.of(new TuitionPaymentDetailsResponseDTO()));

        when(parentService.getChildTuitionPaymentDetails(
                "parent@campussync.edu", 1L, 1L))
                .thenReturn(new TuitionPaymentDetailsResponseDTO());

        when(parentService.getChildTuitionPaymentReceipt(
                "parent@campussync.edu", 1L, 1L))
                .thenReturn(new TuitionPaymentReceiptResponseDTO());

        mockMvc.perform(get("/api/parent/students/1/tuition-payments"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/parent/students/1/tuition-payments/1"))
                .andExpect(status().isOk());

        mockMvc.perform(
                get("/api/parent/students/1/tuition-payments/1/receipt"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(authorities = {"ROLE_PARENT"})
    void childTuitionPaymentEndpoints_withoutPermission_returnForbidden()
            throws Exception {

        mockMvc.perform(get("/api/parent/students/1/tuition-payments"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/parent/students/1/tuition-payments/1"))
                .andExpect(status().isForbidden());

        mockMvc.perform(
                get("/api/parent/students/1/tuition-payments/1/receipt"))
                .andExpect(status().isForbidden());
    }
}
