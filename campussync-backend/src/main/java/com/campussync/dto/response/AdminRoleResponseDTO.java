package com.campussync.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminRoleResponseDTO {

    private Long roleId;
    private String roleCode;
    private String roleName;
    private String description;
    private boolean active;
    private boolean systemRole;
    private List<String> permissions;
}
