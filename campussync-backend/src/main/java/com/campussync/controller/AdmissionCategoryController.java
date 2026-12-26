package com.campussync.controller;

import com.campussync.dto.request.AdmissionCategoryRequestDTO;
import com.campussync.dto.response.AdmissionCategoryResponseDTO;
import com.campussync.service.AdmissionCategoryService;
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
 * Exposes administrative APIs for managing configurable college admission categories.
 */
@RestController
@RequestMapping("/api/admin/admission-categories")
@RequiredArgsConstructor
public class AdmissionCategoryController {

    private final AdmissionCategoryService categoryService;

    @PostMapping
    @PreAuthorize("hasAuthority('ADMISSION_CATEGORY_MANAGE')")
    public ResponseEntity<AdmissionCategoryResponseDTO> createCategory(
            @Valid @RequestBody AdmissionCategoryRequestDTO request) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(categoryService.createCategory(request));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('ADMISSION_CATEGORY_MANAGE')")
    public ResponseEntity<List<AdmissionCategoryResponseDTO>> getAllCategories() {

        return ResponseEntity.ok(categoryService.getAllCategories());
    }

    @GetMapping("/active")
    @PreAuthorize("hasAuthority('ADMISSION_CATEGORY_MANAGE')")
    public ResponseEntity<List<AdmissionCategoryResponseDTO>> getActiveCategories() {

        return ResponseEntity.ok(categoryService.getActiveCategories());
    }

    @PutMapping("/{categoryId}")
    @PreAuthorize("hasAuthority('ADMISSION_CATEGORY_MANAGE')")
    public ResponseEntity<AdmissionCategoryResponseDTO> updateCategory(
            @PathVariable Long categoryId,
            @Valid @RequestBody AdmissionCategoryRequestDTO request) {

        return ResponseEntity.ok(
                categoryService.updateCategory(categoryId, request));
    }

    @PatchMapping("/{categoryId}/deactivate")
    @PreAuthorize("hasAuthority('ADMISSION_CATEGORY_MANAGE')")
    public ResponseEntity<Void> deactivateCategory(
            @PathVariable Long categoryId) {

        categoryService.deactivateCategory(categoryId);
        return ResponseEntity.noContent().build();
    }
}
