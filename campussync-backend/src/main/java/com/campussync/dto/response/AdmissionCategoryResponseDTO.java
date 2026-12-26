package com.campussync.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdmissionCategoryResponseDTO {

    private Long categoryId;
    private String categoryCode;
    private String categoryName;
    private String description;
    private boolean requiresSupportingDocument;
    private boolean active;
}
