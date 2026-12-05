package com.campussync.repository;

import com.campussync.entity.ExaminationForm;
import com.campussync.entity.ExaminationFormSubject;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ExaminationFormSubjectRepository
        extends JpaRepository<ExaminationFormSubject, Long> {

    List<ExaminationFormSubject>
    findByExaminationFormOrderBySubjectSubjectNameAsc(
            ExaminationForm examinationForm
    );

    boolean existsByExaminationFormAndSubjectSubjectId(
            ExaminationForm examinationForm,
            Long subjectId
    );
}
