package com.campussync.dto.response;

import com.campussync.enums.ExaminationSubjectCategory;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExaminationFormSubjectResponseDTO {

    private Long formSubjectId;

    private Long subjectId;

    private String subjectName;

    private String subjectCode;

    private Long originalSemesterId;

    private String originalSemesterName;

    private ExaminationSubjectCategory subjectCategory;
}
