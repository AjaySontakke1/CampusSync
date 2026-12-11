package com.campussync.dto.response;

import com.campussync.enums.ExaminationSubjectAuditAction;
import com.campussync.enums.ExaminationSubjectCategory;

import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExaminationFormSubjectAuditResponseDTO {

    private Long auditId;

    private Long formSubjectId;

    private Long subjectId;

    private String subjectName;

    private String subjectCode;

    private ExaminationSubjectAuditAction action;

    private ExaminationSubjectCategory oldCategory;

    private ExaminationSubjectCategory newCategory;

    private String reason;

    private String performedByEmail;

    private LocalDateTime performedAt;
}
