package com.campussync.service;

import com.campussync.dto.request.AdmissionCategoryRequestDTO;
import com.campussync.dto.response.AdmissionCategoryResponseDTO;
import com.campussync.entity.AdmissionCategory;
import com.campussync.exception.ResourceNotFoundException;
import com.campussync.repository.AdmissionCategoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

/**
 * Handles CRUD and soft deactivation of configurable college admission categories.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class AdmissionCategoryService {

    private final AdmissionCategoryRepository categoryRepository;

    public AdmissionCategoryResponseDTO createCategory(
            AdmissionCategoryRequestDTO request) {

        String code = normalizeCode(request.getCategoryCode());

        if (categoryRepository.existsByCategoryCode(code)) {
            throw new IllegalArgumentException(
                    "Admission category code already exists");
        }

        AdmissionCategory category = AdmissionCategory.builder()
                .categoryCode(code)
                .categoryName(request.getCategoryName().trim())
                .description(normalizeDescription(request.getDescription()))
                .requiresSupportingDocument(
                        request.isRequiresSupportingDocument())
                .active(true)
                .build();

        return mapToResponse(categoryRepository.save(category));
    }

    @Transactional(readOnly = true)
    public List<AdmissionCategoryResponseDTO> getAllCategories() {
        return categoryRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AdmissionCategoryResponseDTO> getActiveCategories() {
        return categoryRepository.findByActiveTrueOrderByCategoryNameAsc()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    public AdmissionCategoryResponseDTO updateCategory(
            Long categoryId,
            AdmissionCategoryRequestDTO request) {

        AdmissionCategory category = findCategory(categoryId);

        if (!category.isActive()) {
            throw new IllegalStateException(
                    "Inactive categories cannot be updated");
        }

        String code = normalizeCode(request.getCategoryCode());

        boolean duplicate = categoryRepository
                .findByCategoryCode(code)
                .filter(existing ->
                        !existing.getCategoryId().equals(categoryId))
                .isPresent();

        if (duplicate) {
            throw new IllegalArgumentException(
                    "Admission category code already exists");
        }

        category.setCategoryCode(code);
        category.setCategoryName(request.getCategoryName().trim());
        category.setDescription(
                normalizeDescription(request.getDescription()));
        category.setRequiresSupportingDocument(
                request.isRequiresSupportingDocument());

        return mapToResponse(categoryRepository.save(category));
    }

    public void deactivateCategory(Long categoryId) {
        AdmissionCategory category = findCategory(categoryId);
        category.setActive(false);
        categoryRepository.save(category);
    }

    private AdmissionCategory findCategory(Long categoryId) {
        return categoryRepository.findById(categoryId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Admission category not found"));
    }

    private String normalizeCode(String code) {
        return code.trim().toUpperCase(Locale.ROOT);
    }

    private String normalizeDescription(String description) {
        return description == null || description.isBlank()
                ? null
                : description.trim();
    }

    private AdmissionCategoryResponseDTO mapToResponse(
            AdmissionCategory category) {

        return AdmissionCategoryResponseDTO.builder()
                .categoryId(category.getCategoryId())
                .categoryCode(category.getCategoryCode())
                .categoryName(category.getCategoryName())
                .description(category.getDescription())
                .requiresSupportingDocument(
                        category.isRequiresSupportingDocument())
                .active(category.isActive())
                .build();
    }
}
