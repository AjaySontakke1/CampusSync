package com.campussync.controller;

import com.campussync.config.SecurityConfig;
import com.campussync.dto.AnnouncementResponseDTO;
import com.campussync.dto.AssignmentProgressDTO;
import com.campussync.dto.ExamResultResponseDTO;
import com.campussync.dto.LeaveRequestResponseDTO;
import com.campussync.dto.LectureNoteResponseDTO;
import com.campussync.dto.TimetableResponseDTO;
import com.campussync.dto.request.ExaminationFormRequestDTO;
import com.campussync.dto.request.FeeConcessionRequestDTO;
import com.campussync.dto.response.ExamFeeEligibilityResponseDTO;
import com.campussync.dto.response.ExaminationFormResponseDTO;
import com.campussync.dto.response.ExaminationSessionResponseDTO;
import com.campussync.dto.response.FeeConcessionResponseDTO;
import com.campussync.dto.response.StudentFeeDetailsResponseDTO;
import com.campussync.dto.response.TuitionPaymentDetailsResponseDTO;
import com.campussync.dto.response.TuitionPaymentReceiptResponseDTO;
import com.campussync.repository.UserRepository;
import com.campussync.service.AuthorizationService;
import com.campussync.service.ExamFeeCalculationService;
import com.campussync.service.ExamPaymentService;
import com.campussync.service.ExaminationFormService;
import com.campussync.service.ExaminationScheduleService;
import com.campussync.service.ExaminationSessionService;
import com.campussync.service.FeeConcessionService;
import com.campussync.service.HallTicketPdfService;
import com.campussync.service.HallTicketService;
import com.campussync.service.JwtService;
import com.campussync.service.StudentService;
import com.campussync.service.TuitionPaymentReceiptPdfService;
import com.campussync.service.TuitionPaymentService;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(StudentController.class)
@Import(SecurityConfig.class)
class StudentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private StudentService studentService;

    @MockitoBean
    private FeeConcessionService feeConcessionService;

    @MockitoBean
    private ExaminationFormService examinationFormService;

    @MockitoBean
    private ExaminationSessionService examinationSessionService;

    @MockitoBean
    private ExaminationScheduleService examinationScheduleService;

    @MockitoBean
    private HallTicketService hallTicketService;

    @MockitoBean
    private HallTicketPdfService hallTicketPdfService;

    @MockitoBean
    private ExamFeeCalculationService examFeeCalculationService;

    @MockitoBean
    private ExamPaymentService examPaymentService;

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
    @WithMockUser(username = "student@campussync.edu", authorities = {
            "ROLE_STUDENT",
            "ASSIGNMENT_VIEW_OWN",
            "EXAM_RESULT_VIEW_OWN",
            "FEE_VIEW_OWN",
            "FEE_CONCESSION_REQUEST",
            "EXAM_ELIGIBILITY_VIEW_OWN",
            "EXAM_SESSION_VIEW",
            "EXAM_FORM_SUBMIT",
            "EXAM_FORM_VIEW_OWN",
            "LECTURE_NOTE_VIEW",
            "TIMETABLE_VIEW_OWN",
            "LEAVE_REQUEST_VIEW_OWN",
            "NOTICE_VIEW"
    })
    void allStudentEndpoints_withVerifiedSeedPermissions_succeed() throws Exception {
        when(studentService.getMyAssignments("student@campussync.edu"))
                .thenReturn(List.of(new AssignmentProgressDTO()));
        when(studentService.getMyExamResults("student@campussync.edu"))
                .thenReturn(List.of(new ExamResultResponseDTO()));
        when(studentService.getMyFeeDetails("student@campussync.edu"))
                .thenReturn(List.of(new StudentFeeDetailsResponseDTO()));
        when(feeConcessionService.requestConcession(any(FeeConcessionRequestDTO.class), eq("student@campussync.edu")))
                .thenReturn(new FeeConcessionResponseDTO());
        when(studentService.checkMyExamFeeEligibility("student@campussync.edu"))
                .thenReturn(new ExamFeeEligibilityResponseDTO());
        when(examinationSessionService.getAvailableSessions())
                .thenReturn(List.of(new ExaminationSessionResponseDTO()));
        when(examinationFormService.submitForm(eq("student@campussync.edu"), any(ExaminationFormRequestDTO.class)))
                .thenReturn(new ExaminationFormResponseDTO());
        when(examinationFormService.getMyForms("student@campussync.edu"))
                .thenReturn(List.of(new ExaminationFormResponseDTO()));
        when(studentService.getMyLectureNotes("student@campussync.edu"))
                .thenReturn(List.of(new LectureNoteResponseDTO()));
        when(studentService.getMyTimetable("student@campussync.edu"))
                .thenReturn(List.of(new TimetableResponseDTO()));
        when(studentService.getMyLeaveRequests("student@campussync.edu"))
                .thenReturn(List.of(new LeaveRequestResponseDTO()));
        when(studentService.getMyAnnouncements())
                .thenReturn(List.of(new AnnouncementResponseDTO()));

        FeeConcessionRequestDTO concessionRequest = new FeeConcessionRequestDTO();
        concessionRequest.setFeeId(1L);
        concessionRequest.setAmount(new BigDecimal("1000.00"));
        concessionRequest.setReason("Scholarship");

        ExaminationFormRequestDTO formRequest = new ExaminationFormRequestDTO();
        formRequest.setExaminationSessionId(1L);

        mockMvc.perform(get("/api/student/assignments")).andExpect(status().isOk());
        mockMvc.perform(get("/api/student/results")).andExpect(status().isOk());
        mockMvc.perform(get("/api/student/fees")).andExpect(status().isOk());
        mockMvc.perform(post("/api/student/fees/concessions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(concessionRequest)))
                .andExpect(status().isCreated());
        mockMvc.perform(get("/api/student/exam-fee-eligibility")).andExpect(status().isOk());
        mockMvc.perform(get("/api/student/examination-sessions/available")).andExpect(status().isOk());
        mockMvc.perform(post("/api/student/examination-forms")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(formRequest)))
                .andExpect(status().isCreated());
        mockMvc.perform(get("/api/student/examination-forms")).andExpect(status().isOk());
        mockMvc.perform(get("/api/student/lecture-notes")).andExpect(status().isOk());
        mockMvc.perform(get("/api/student/timetable")).andExpect(status().isOk());
        mockMvc.perform(get("/api/student/leave-requests")).andExpect(status().isOk());
        mockMvc.perform(get("/api/student/announcements")).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(authorities = {"ROLE_STUDENT"})
    void allStudentEndpoints_withoutPermissions_returnForbidden() throws Exception {
        FeeConcessionRequestDTO concessionRequest = new FeeConcessionRequestDTO();
        concessionRequest.setFeeId(1L);
        concessionRequest.setAmount(new BigDecimal("1000.00"));
        concessionRequest.setReason("Scholarship");

        ExaminationFormRequestDTO formRequest = new ExaminationFormRequestDTO();
        formRequest.setExaminationSessionId(1L);

        mockMvc.perform(get("/api/student/assignments")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/student/results")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/student/fees")).andExpect(status().isForbidden());
        mockMvc.perform(post("/api/student/fees/concessions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(concessionRequest)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/student/exam-fee-eligibility")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/student/examination-sessions/available")).andExpect(status().isForbidden());
        mockMvc.perform(post("/api/student/examination-forms")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(formRequest)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/student/examination-forms")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/student/lecture-notes")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/student/timetable")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/student/leave-requests")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/student/announcements")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(
            username = "student@campussync.edu",
            authorities = {"ROLE_STUDENT", "FEE_VIEW_OWN"}
    )
    void tuitionPaymentEndpoints_withPermission_returnOk() throws Exception {

        when(studentService.getMyTuitionPaymentHistory(
                "student@campussync.edu"))
                .thenReturn(List.of(new TuitionPaymentDetailsResponseDTO()));

        when(studentService.getMyTuitionPaymentDetails(
                1L, "student@campussync.edu"))
                .thenReturn(new TuitionPaymentDetailsResponseDTO());

        when(studentService.getMyTuitionPaymentReceipt(
                1L, "student@campussync.edu"))
                .thenReturn(new TuitionPaymentReceiptResponseDTO());

        mockMvc.perform(get("/api/student/tuition-payments"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/student/tuition-payments/1"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/student/tuition-payments/1/receipt"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(authorities = {"ROLE_STUDENT"})
    void tuitionPaymentEndpoints_withoutPermission_returnForbidden()
            throws Exception {

        mockMvc.perform(get("/api/student/tuition-payments"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/student/tuition-payments/1"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/student/tuition-payments/1/receipt"))
                .andExpect(status().isForbidden());
    }
}
