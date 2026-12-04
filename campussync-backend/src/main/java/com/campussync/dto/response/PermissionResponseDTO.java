package com.campussync.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PermissionResponseDTO {

    private Long permissionId;
    private String permissionCode;
    private String permissionName;
    private String module;
    private String description;
    private boolean active;
}
