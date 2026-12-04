package com.campussync.dto.response;

import com.campussync.enums.Role;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminUserResponseDTO {

    private Long id;
    private String username;
    private String email;
    private String firstName;
    private String lastName;
    private Role legacyRole;
    private List<String> roles;
    private Boolean active;
    private boolean emailVerified;
    private boolean passwordSet;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
