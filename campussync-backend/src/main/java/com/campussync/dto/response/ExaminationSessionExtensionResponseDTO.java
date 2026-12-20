package com.campussync.dto.response;

import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExaminationSessionExtensionResponseDTO {

    private Long extensionId;

    private Long examinationSessionId;

    private LocalDate previousEndDate;

    private LocalDate newEndDate;

    private String reason;

    private Long extendedById;

    private String extendedByName;

    private LocalDateTime extendedAt;
}
