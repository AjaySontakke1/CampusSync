package com.campussync.controller;

import com.campussync.dto.request.FeeConcessionRuleRequestDTO;
import com.campussync.dto.response.FeeConcessionRuleResponseDTO;
import com.campussync.service.FeeConcessionRuleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Exposes administrative APIs for managing configurable category-based fee concession rules.
 */
@RestController
@RequestMapping("/api/admin/fee-concession-rules")
@RequiredArgsConstructor
public class AdminFeeConcessionRuleController {

    private final FeeConcessionRuleService ruleService;

    @PostMapping
    @PreAuthorize("hasAuthority('FEE_CONCESSION_RULE_MANAGE')")
    public ResponseEntity<FeeConcessionRuleResponseDTO> createRule(
            @Valid @RequestBody FeeConcessionRuleRequestDTO request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ruleService.createRule(request));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('FEE_CONCESSION_RULE_VIEW')")
    public ResponseEntity<List<FeeConcessionRuleResponseDTO>> getAllRules() {

        return ResponseEntity.ok(ruleService.getAllRules());
    }

    @GetMapping("/active")
    @PreAuthorize("hasAuthority('FEE_CONCESSION_RULE_VIEW')")
    public ResponseEntity<List<FeeConcessionRuleResponseDTO>> getActiveRules() {

        return ResponseEntity.ok(ruleService.getActiveRules());
    }

    @GetMapping("/category/{categoryId}")
    @PreAuthorize("hasAuthority('FEE_CONCESSION_RULE_VIEW')")
    public ResponseEntity<List<FeeConcessionRuleResponseDTO>> getActiveRulesByCategory(
            @PathVariable Long categoryId) {

        return ResponseEntity.ok(ruleService.getActiveRulesByCategory(categoryId));
    }

    @PutMapping("/{ruleId}")
    @PreAuthorize("hasAuthority('FEE_CONCESSION_RULE_MANAGE')")
    public ResponseEntity<FeeConcessionRuleResponseDTO> updateRule(
            @PathVariable Long ruleId,
            @Valid @RequestBody FeeConcessionRuleRequestDTO request) {

        return ResponseEntity.ok(ruleService.updateRule(ruleId, request));
    }

    @PatchMapping("/{ruleId}/deactivate")
    @PreAuthorize("hasAuthority('FEE_CONCESSION_RULE_MANAGE')")
    public ResponseEntity<Void> deactivateRule(
            @PathVariable Long ruleId) {

        ruleService.deactivateRule(ruleId);
        return ResponseEntity.noContent().build();
    }
}
