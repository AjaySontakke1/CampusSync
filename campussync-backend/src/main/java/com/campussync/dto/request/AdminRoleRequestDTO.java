package com.campussync.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class AdminRoleRequestDTO {

    @NotBlank(message = "Role code is required")
    @Size(max = 50, message = "Role code cannot exceed 50 characters")
    @Pattern(regexp = "^[A-Za-z0-9_]+$", message = "Role code can only contain letters, numbers, and underscores")
    private String roleCode;

    @NotBlank(message = "Role name is required")
    @Size(max = 100, message = "Role name cannot exceed 100 characters")
    private String roleName;

    @Size(max = 300, message = "Description cannot exceed 300 characters")
    private String description;
}
