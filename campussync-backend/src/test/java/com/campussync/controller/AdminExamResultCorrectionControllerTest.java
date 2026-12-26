package com.campussync.controller;

import com.campussync.config.SecurityConfig;
import com.campussync.dto.request.ExamResultCorrectionDTO;
import com.campussync.dto.response.ExamResultCorrectionHistoryResponseDTO;
import com.campussync.repository.UserRepository;
import com.campussync.service.AuthorizationService;
import com.campussync.service.ExamResultCorrectionRequestService;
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

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AdminExamResultCorrectionController.class)
@Import(SecurityConfig.class)
class AdminExamResultCorrectionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ExamResultCorrectionRequestService correctionService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private AuthorizationService authorizationService;

    @Test
    @WithMockUser(username = "exam.officer@campussync.edu",
            authorities = {"ROLE_EXAM_OFFICER", "EXAM_RESULT_CORRECTION_MANAGE"})
    void correctResult_withManagePermission_returnsOk() throws Exception {
        ExamResultCorrectionDTO dto = new ExamResultCorrectionDTO();
        dto.setNewMarks(75);
        dto.setCorrectionReason("Verified against original record");

        ExamResultCorrectionHistoryResponseDTO response =
                ExamResultCorrectionHistoryResponseDTO.builder()
                        .historyId(1L)
                        .examResultId(25L)
                        .correctionRequestId(12L)
                        .oldMarks(65)
                        .newMarks(75)
                        .maxMarks(100)
                        .oldGrade("B")
                        .newGrade("B+")
                        .oldStatus("PASS")
                        .newStatus("PASS")
                        .correctionReason("Verified against original record")
                        .correctedBy("Exam Officer")
                        .correctedAt(LocalDateTime.now())
                        .build();

        when(correctionService.correctPublishedResult(
                eq(12L),
                any(ExamResultCorrectionDTO.class),
                eq("exam.officer@campussync.edu")))
                .thenReturn(response);

        mockMvc.perform(put("/api/admin/result-correction-requests/12/correct")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.oldMarks").value(65))
                .andExpect(jsonPath("$.newMarks").value(75));
    }

    @Test
    @WithMockUser(username = "teacher@campussync.edu",
            authorities = {"ROLE_TEACHER", "EXAM_RESULT_ENTRY_CREATE"})
    void correctResult_asTeacherWithoutPermission_returnsForbidden() throws Exception {
        ExamResultCorrectionDTO dto = new ExamResultCorrectionDTO();
        dto.setNewMarks(75);
        dto.setCorrectionReason("Unauthorized attempt");

        mockMvc.perform(put("/api/admin/result-correction-requests/12/correct")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "student@campussync.edu",
            authorities = {"ROLE_STUDENT", "EXAM_RESULT_VIEW_OWN"})
    void correctResult_asStudentWithoutPermission_returnsForbidden() throws Exception {
        ExamResultCorrectionDTO dto = new ExamResultCorrectionDTO();
        dto.setNewMarks(90);
        dto.setCorrectionReason("Unauthorized attempt");

        mockMvc.perform(put("/api/admin/result-correction-requests/12/correct")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "exam.officer@campussync.edu",
            authorities = {"ROLE_EXAM_OFFICER", "EXAM_RESULT_CORRECTION_VIEW"})
    void getCorrectionHistory_withViewPermission_returnsOk() throws Exception {
        ExamResultCorrectionHistoryResponseDTO entry =
                ExamResultCorrectionHistoryResponseDTO.builder()
                        .historyId(1L)
                        .examResultId(25L)
                        .oldMarks(65)
                        .newMarks(75)
                        .maxMarks(100)
                        .build();

        when(correctionService.getCorrectionHistory(25L)).thenReturn(List.of(entry));

        mockMvc.perform(get("/api/admin/result-correction-requests/results/25/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].oldMarks").value(65))
                .andExpect(jsonPath("$[0].newMarks").value(75));
    }

    @Test
    @WithMockUser(username = "teacher@campussync.edu", authorities = {"ROLE_TEACHER"})
    void getCorrectionHistory_withoutViewPermission_returnsForbidden() throws Exception {
        mockMvc.perform(get("/api/admin/result-correction-requests/results/25/history"))
                .andExpect(status().isForbidden());
    }
}
