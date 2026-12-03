package com.campussync.controller;

import com.campussync.config.SecurityConfig;
import com.campussync.dto.request.ExaminationFormReviewDTO;
import com.campussync.dto.request.ExaminationSessionRequestDTO;
import com.campussync.dto.response.ExaminationFormReviewResponseDTO;
import com.campussync.dto.response.ExaminationSessionResponseDTO;
import com.campussync.enums.ExamSessionStatus;
import com.campussync.enums.ExaminationFormStatus;
import com.campussync.repository.UserRepository;
import com.campussync.service.AuthorizationService;
import com.campussync.service.ExaminationFormService;
import com.campussync.service.ExaminationSessionService;
import com.campussync.service.JwtService;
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
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AdminExaminationController.class)
@Import(SecurityConfig.class)
class AdminExaminationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ExaminationSessionService sessionService;

    @MockitoBean
    private ExaminationFormService examinationFormService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private AuthorizationService authorizationService;

    @Test
    @WithMockUser(authorities = {"ROLE_ADMIN", "EXAM_SESSION_VIEW"})
    void getSessions_withViewPermission_returnsOk() throws Exception {
        ExaminationSessionResponseDTO dto = ExaminationSessionResponseDTO.builder()
                .examinationSessionId(1L)
                .examinationName("Winter 2026")
                .status(ExamSessionStatus.OPEN)
                .build();

        when(sessionService.getAllSessions()).thenReturn(List.of(dto));

        mockMvc.perform(get("/api/admin/examinations/sessions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].examinationSessionId").value(1L));
    }

    @Test
    @WithMockUser(authorities = {"ROLE_ADMIN", "EXAM_FORM_VIEW"})
    void getSessions_withoutViewPermission_returnsForbidden() throws Exception {
        mockMvc.perform(get("/api/admin/examinations/sessions"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(authorities = {"ROLE_ADMIN", "EXAM_SESSION_MANAGE"})
    void manageSessions_withManagePermission_returnsAllowed() throws Exception {
        ExaminationSessionRequestDTO request = new ExaminationSessionRequestDTO();
        request.setExaminationName("Winter 2026");
        request.setSemesterId(1L);
        request.setAcademicYearId(1L);
        request.setFormStartDate(LocalDate.now());
        request.setFormEndDate(LocalDate.now().plusDays(15));

        ExaminationSessionResponseDTO response = ExaminationSessionResponseDTO.builder()
                .examinationSessionId(1L)
                .examinationName("Winter 2026")
                .status(ExamSessionStatus.OPEN)
                .build();

        when(sessionService.createSession(any(ExaminationSessionRequestDTO.class))).thenReturn(response);
        when(sessionService.openSession(1L)).thenReturn(response);
        when(sessionService.closeSession(1L)).thenReturn(response);
        when(sessionService.completeSession(1L)).thenReturn(response);

        mockMvc.perform(post("/api/admin/examinations/sessions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.examinationSessionId").value(1L));

        mockMvc.perform(put("/api/admin/examinations/sessions/1/open"))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/admin/examinations/sessions/1/close"))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/admin/examinations/sessions/1/complete"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(authorities = {"ROLE_ADMIN", "EXAM_SESSION_VIEW"})
    void manageSessions_withoutManagePermission_returnsForbidden() throws Exception {
        ExaminationSessionRequestDTO request = new ExaminationSessionRequestDTO();
        request.setExaminationName("Winter 2026");
        request.setSemesterId(1L);
        request.setAcademicYearId(1L);
        request.setFormStartDate(LocalDate.now());
        request.setFormEndDate(LocalDate.now().plusDays(15));

        mockMvc.perform(post("/api/admin/examinations/sessions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/admin/examinations/sessions/1/open"))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/admin/examinations/sessions/1/close"))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/admin/examinations/sessions/1/complete"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(authorities = {"ROLE_ADMIN", "EXAM_FORM_VIEW"})
    void getFormsBySession_withFormViewPermission_returnsOk() throws Exception {
        ExaminationFormReviewResponseDTO dto = ExaminationFormReviewResponseDTO.builder()
                .examinationFormId(10L)
                .examinationSessionId(1L)
                .status(ExaminationFormStatus.SUBMITTED)
                .build();

        when(examinationFormService.getFormsBySession(eq(1L), isNull())).thenReturn(List.of(dto));

        mockMvc.perform(get("/api/admin/examinations/sessions/1/forms"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].examinationFormId").value(10L));
    }

    @Test
    @WithMockUser(authorities = {"ROLE_ADMIN", "EXAM_SESSION_VIEW"})
    void getFormsBySession_withoutFormViewPermission_returnsForbidden() throws Exception {
        mockMvc.perform(get("/api/admin/examinations/sessions/1/forms"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "exam@campussync.edu", authorities = {"ROLE_ADMIN", "EXAM_FORM_REVIEW"})
    void reviewForm_withReviewPermission_returnsOk() throws Exception {
        ExaminationFormReviewDTO request = new ExaminationFormReviewDTO();
        request.setDecision("APPROVE");
        request.setRemarks("Verified");

        ExaminationFormReviewResponseDTO response = ExaminationFormReviewResponseDTO.builder()
                .examinationFormId(10L)
                .status(ExaminationFormStatus.APPROVED)
                .reviewedBy("exam@campussync.edu")
                .build();

        when(examinationFormService.reviewForm(eq(10L), any(ExaminationFormReviewDTO.class), eq("exam@campussync.edu")))
                .thenReturn(response);

        mockMvc.perform(put("/api/admin/examinations/forms/10/review")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.examinationFormId").value(10L))
                .andExpect(jsonPath("$.status").value("APPROVED"));
    }

    @Test
    @WithMockUser(authorities = {"ROLE_ADMIN", "EXAM_FORM_VIEW"})
    void reviewForm_withoutReviewPermission_returnsForbidden() throws Exception {
        ExaminationFormReviewDTO request = new ExaminationFormReviewDTO();
        request.setDecision("APPROVE");
        request.setRemarks("Verified");

        mockMvc.perform(put("/api/admin/examinations/forms/10/review")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }
}
