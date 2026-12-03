package com.campussync.controller;

import com.campussync.config.SecurityConfig;
import com.campussync.dto.FeeStructureRequestDTO;
import com.campussync.dto.FeeStructureResponseDTO;
import com.campussync.repository.UserRepository;
import com.campussync.service.AuthorizationService;
import com.campussync.service.FeeStructureService;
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

import java.math.BigDecimal;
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

@WebMvcTest(FeeStructureController.class)
@Import(SecurityConfig.class)
class FeeStructureControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private FeeStructureService feeStructureService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private AuthorizationService authorizationService;

    @Test
    @WithMockUser(authorities = {"ROLE_ADMIN", "FEE_STRUCTURE_VIEW"})
    void getFeeStructures_withViewPermission_returnsOk() throws Exception {
        FeeStructureResponseDTO dto = FeeStructureResponseDTO.builder()
                .feeStructureId(1L)
                .courseId(10L)
                .courseName("B.Tech CS")
                .amount(new BigDecimal("50000.00"))
                .dueDate(LocalDate.now().plusDays(30))
                .active(true)
                .build();

        when(feeStructureService.getAllFeeStructures()).thenReturn(List.of(dto));
        when(feeStructureService.getFeeStructureById(1L)).thenReturn(dto);

        mockMvc.perform(get("/api/admin/fee-structures"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].feeStructureId").value(1L));

        mockMvc.perform(get("/api/admin/fee-structures/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.feeStructureId").value(1L));
    }

    @Test
    @WithMockUser(authorities = {"ROLE_ADMIN", "FEE_VIEW"})
    void getFeeStructures_withoutViewPermission_returnsForbidden() throws Exception {
        mockMvc.perform(get("/api/admin/fee-structures"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/admin/fee-structures/1"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(authorities = {"ROLE_ADMIN", "FEE_STRUCTURE_ASSIGN"})
    void assignFeeStructure_withAssignPermission_returnsOk() throws Exception {
        when(feeStructureService.assignFeeStructureToStudents(1L)).thenReturn(5);

        mockMvc.perform(post("/api/admin/fee-structures/1/assign"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.feeStructureId").value(1L))
                .andExpect(jsonPath("$.generatedCount").value(5))
                .andExpect(jsonPath("$.message").value("Fee assigned successfully"));
    }

    @Test
    @WithMockUser(authorities = {"ROLE_ADMIN", "FEE_STRUCTURE_VIEW"})
    void assignFeeStructure_withoutAssignPermission_returnsForbidden() throws Exception {
        mockMvc.perform(post("/api/admin/fee-structures/1/assign"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(authorities = {"ROLE_ADMIN", "FEE_STRUCTURE_CREATE"})
    void createFeeStructure_withCreatePermission_returnsCreated() throws Exception {
        FeeStructureRequestDTO request = new FeeStructureRequestDTO();
        request.setCourseId(10L);
        request.setAcademicYearId(1L);
        request.setAmount(new BigDecimal("50000.00"));
        request.setDueDate(LocalDate.now().plusDays(30));

        FeeStructureResponseDTO response = FeeStructureResponseDTO.builder()
                .feeStructureId(1L)
                .courseId(10L)
                .amount(new BigDecimal("50000.00"))
                .active(true)
                .build();

        when(feeStructureService.createFeeStructure(any(FeeStructureRequestDTO.class)))
                .thenReturn(response);

        mockMvc.perform(post("/api/admin/fee-structures")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.feeStructureId").value(1L));
    }

    @Test
    @WithMockUser(authorities = {"ROLE_ADMIN", "FEE_STRUCTURE_VIEW"})
    void createFeeStructure_withoutCreatePermission_returnsForbidden() throws Exception {
        FeeStructureRequestDTO request = new FeeStructureRequestDTO();
        request.setCourseId(10L);
        request.setAcademicYearId(1L);
        request.setAmount(new BigDecimal("50000.00"));
        request.setDueDate(LocalDate.now().plusDays(30));

        mockMvc.perform(post("/api/admin/fee-structures")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(authorities = {"ROLE_ADMIN", "FEE_STRUCTURE_UPDATE"})
    void updateFeeStructure_withUpdatePermission_returnsOk() throws Exception {
        FeeStructureRequestDTO request = new FeeStructureRequestDTO();
        request.setCourseId(10L);
        request.setAcademicYearId(1L);
        request.setAmount(new BigDecimal("55000.00"));
        request.setDueDate(LocalDate.now().plusDays(30));

        FeeStructureResponseDTO response = FeeStructureResponseDTO.builder()
                .feeStructureId(1L)
                .courseId(10L)
                .amount(new BigDecimal("55000.00"))
                .active(true)
                .build();

        when(feeStructureService.updateFeeStructure(eq(1L), any(FeeStructureRequestDTO.class)))
                .thenReturn(response);

        mockMvc.perform(put("/api/admin/fee-structures/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.feeStructureId").value(1L));
    }

    @Test
    @WithMockUser(authorities = {"ROLE_ADMIN", "FEE_STRUCTURE_VIEW"})
    void updateFeeStructure_withoutUpdatePermission_returnsForbidden() throws Exception {
        FeeStructureRequestDTO request = new FeeStructureRequestDTO();
        request.setCourseId(10L);
        request.setAcademicYearId(1L);
        request.setAmount(new BigDecimal("55000.00"));
        request.setDueDate(LocalDate.now().plusDays(30));

        mockMvc.perform(put("/api/admin/fee-structures/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(authorities = {"ROLE_ADMIN", "FEE_STRUCTURE_DEACTIVATE"})
    void deactivateFeeStructure_withDeactivatePermission_returnsNoContent() throws Exception {
        doNothing().when(feeStructureService).deactivateFeeStructure(1L);

        mockMvc.perform(delete("/api/admin/fee-structures/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser(authorities = {"ROLE_ADMIN", "FEE_STRUCTURE_VIEW"})
    void deactivateFeeStructure_withoutDeactivatePermission_returnsForbidden() throws Exception {
        mockMvc.perform(delete("/api/admin/fee-structures/1"))
                .andExpect(status().isForbidden());
    }
}
