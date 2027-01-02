package com.campussync.controller;

import com.campussync.config.SecurityConfig;
import com.campussync.dto.request.FeeConcessionDecisionDTO;
import com.campussync.dto.response.FeeConcessionResponseDTO;
import com.campussync.enums.FeeConcessionStatus;
import com.campussync.repository.UserRepository;
import com.campussync.service.AuthorizationService;
import com.campussync.service.FeeConcessionService;
import com.campussync.service.JwtService;
import com.campussync.service.TuitionPaymentPersistenceService;
import com.campussync.service.TuitionPaymentReceiptPdfService;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AdminFeeController.class)
@Import(SecurityConfig.class)
class AdminFeeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private FeeConcessionService feeConcessionService;

    @MockitoBean
    private TuitionPaymentPersistenceService tuitionPaymentPersistenceService;

    @MockitoBean
    private TuitionPaymentReceiptPdfService tuitionPaymentReceiptPdfService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private AuthorizationService authorizationService;

    @Test
    @WithMockUser(authorities = {"ROLE_ADMIN", "FEE_CONCESSION_VIEW"})
    void getPendingConcessions_withViewPermission_returnsOk() throws Exception {
        FeeConcessionResponseDTO dto = FeeConcessionResponseDTO.builder()
                .concessionId(1L)
                .feeId(10L)
                .studentId(100L)
                .amount(new BigDecimal("5000.00"))
                .status(FeeConcessionStatus.PENDING)
                .build();

        when(feeConcessionService.getPendingRequests()).thenReturn(List.of(dto));

        mockMvc.perform(get("/api/admin/fees/concessions/pending"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].concessionId").value(1L));
    }

    @Test
    @WithMockUser(authorities = {"ROLE_ADMIN", "FEE_VIEW"})
    void getPendingConcessions_withoutViewPermission_returnsForbidden() throws Exception {
        mockMvc.perform(get("/api/admin/fees/concessions/pending"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "accounts@campussync.edu", authorities = {"ROLE_ADMIN", "FEE_CONCESSION_APPROVE"})
    void decideConcession_withApprovePermission_returnsOk() throws Exception {
        FeeConcessionDecisionDTO request = new FeeConcessionDecisionDTO();
        request.setDecision("APPROVE");
        request.setAdminRemarks("Approved");

        FeeConcessionResponseDTO response = FeeConcessionResponseDTO.builder()
                .concessionId(1L)
                .status(FeeConcessionStatus.APPROVED)
                .approvedBy("accounts@campussync.edu")
                .build();

        when(feeConcessionService.decideConcession(eq(1L), any(FeeConcessionDecisionDTO.class), eq("accounts@campussync.edu")))
                .thenReturn(response);

        mockMvc.perform(put("/api/admin/fees/concessions/1/decision")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.concessionId").value(1L))
                .andExpect(jsonPath("$.status").value("APPROVED"));
    }

    @Test
    @WithMockUser(authorities = {"ROLE_ADMIN", "FEE_CONCESSION_VIEW"})
    void decideConcession_withoutApprovePermission_returnsForbidden() throws Exception {
        FeeConcessionDecisionDTO request = new FeeConcessionDecisionDTO();
        request.setDecision("APPROVE");

        mockMvc.perform(put("/api/admin/fees/concessions/1/decision")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }
}
